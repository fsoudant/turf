package com.fsoudant.turf.thurstone;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Pipeline Thurstone ADAPTE au modele : Course ------ Participation ------
 * Cheval / Entraineur / Jockey ENTREE (CSV exportes de votre base, tries par
 * date croissante) : courses.csv :
 * raceId;date(YYYYMMDD);typeCourse(0-5);hippodromeId;distance partants.csv :
 * raceId;horseId;trainerId;jockeyId;place;corde;poids;cote;handicapDistance ->
 * place = Participation.place (1..n placé, 100 non placé, null éliminé) ->
 * corde = Participation.corde (0 si inconnue) -> cote = Participation.cote (0
 * si inconnue, sert au benchmark marche) -> handicapDistance =
 * Participation.distance - Course.distance : le partant court
 * participation.distance (metres reels, recul inclus) sur une course de
 * Course.distance. L'handicap (recul) est la DIFFERENCE entre les deux.
 * Pénalise thetaEff : -coefHandicap * (distPartant - distCourse). -> typeCourse
 * = Course.typeCourse.uid (0 Cross ... 5 Trot Monte) FORMULE PAR PARTICIPATION
 * : thetaEff = thetaCheval(global+specialite typeCourse) +
 * thetaEntraineur(global+specialite) + thetaJockey(global+specialite) +
 * thetaHippodrome - lambda * (poids - 56) - cc * (corde - cordeMoyenne) //
 * effet du numero de corde BACKTEST : compare le modele AU MARCHE (cotes) :
 * log-loss, top-1, top-3, et KL(model || marche) pour mesurer l'information
 * ajoutee. Usage : java ThurstonePipeline2 courses.csv partants.csv [--sep ,]
 * [--holdout .10] [--sweep]
 */
public class ThurstonePipeline {
	// ==================== Etat : chaque entite a un theta global + 6
	// specialites ====================
	static final class Etat {
		long[] lH, lT, lJ; // derniere journee (decay)
		int nh, nt, nj, nhp;
		int[] nH;
		double[] residus2;
		double[][] sH, sT, sJ; // specialite par typeCourse (delta)
		double[] tH, tT, tJ, tHp; // theta global
		double[] vH, vT, vJ, vHp; // variance estimation globale
		double[][] vsH, vsT, vsJ; // variance par specialite

		static double[] filled(final int n, final double v) {
			final double[] a = new double[n];
			Arrays.fill(a, v);
			return a;
		}

		Etat(final int nh, final int nt, final int nj, final int nhp, final double biasDebut) {
			this.nh = nh;
			this.nt = nt;
			this.nj = nj;
			this.nhp = nhp;
			tH = filled(nh, MU + biasDebut);
			tT = filled(nt, MU);
			tJ = filled(nj, MU);
			tHp = filled(nhp, MU);
			sH = new double[nh][NTYPES];
			sT = new double[nt][NTYPES];
			sJ = new double[nj][NTYPES];
			vH = filled(nh, S0 * S0);
			vT = filled(nt, S0 * S0);
			vJ = filled(nj, S0 * S0);
			vHp = filled(nhp, S0 * S0);
			vsH = new double[nh][NTYPES];
			vsT = new double[nt][NTYPES];
			vsJ = new double[nj][NTYPES];
			for (final double[] a : vsH)
				Arrays.fill(a, S0 * S0);
			for (final double[] a : vsT)
				Arrays.fill(a, S0 * S0);
			for (final double[] a : vsJ)
				Arrays.fill(a, S0 * S0);
			lH = new long[nh];
			lT = new long[nt];
			lJ = new long[nj];
			nH = new int[nh];
			residus2 = new double[nh];
		}
	}

	// ==================== Parametres ====================
	record P(double eta, double sigmaPop, double sigPred, double lambdaPoids, double gamma, double partH, double partT,
			double partJ, double partHippo, double coefCorde, double coefHandicap, double wSpec, double biasDebut) {
		private static P defaut() {
			// partHippo = 0 : l'effet hippodrome est commun a tous les partants
			// d'une course, il n'est PAS identifiable par les duels internes.
			// sigPred : bruit de PREDICTION (calibration), independant du
			// sigmaPop
			// d'apprentissage. 1.5 par defaut : voir --sweep pour l'affiner.
			return new P(0.30, 1.0, 1.5, 0.03, 0.999, 0.50, 0.15, 0.25, 0.0, 0.02, 0.008, 0.35, -0.2);
		}

		@Override
		public String toString() {
			return String.format("e=%.2f sp=%.2f sigP=%.2f lam=%.3f corde=%.3f hcp=%.4f spec=%.2f", eta, sigmaPop,
					sigPred, lambdaPoids, coefCorde, coefHandicap, wSpec);
		}
	}

	// ==================== Backtest : modele vs marche (cotes)
	// ====================
	record Metrics(double logLoss, //
			double top1, double top3, double mktLogLoss, double mktTop1, double mktTop3, //
			int nBt, double modLLmkt, double modTop1mkt, double modTop3mkt, int nMkt, //
			double bestAlpha, double blendLL, double bestGamma, double gammaLL) {
	}

	public static final double MU = 0.0;
	public static final double S0 = 2.0;
	// ==================== Export des features (dataset ML)
	// ====================
	private static PrintWriter featuresOut = null;
	// ==================== Base en memoire ====================
	private static Map<String, Integer> idH = new HashMap<>(), idT = new HashMap<>(), idJ = new HashMap<>(),
			idHippo = new HashMap<>();
	private static List<String> nameH = new ArrayList<>(), nameT = new ArrayList<>(), nameJ = new ArrayList<>(),
			nameHippo = new ArrayList<>();
	private static int nRaces, nRunners;
	private static final int NTYPES = 6; // uid TypeCourse : 0..5
	private static final double POIDS_REF = 56.0;
	private static double[] raceCordeMoy; // corde moyenne du champ (effet corde
	// relatif)
	private static long[] raceDay; // date de la course
	private static int[] raceHippo;
	private static int[] raceStart; // offsets des courses
	private static int[] raceType; // typeCourse (0..5)
	private static int[] rH, rT, rJ; // entites par partant
	private static final Random RNG = new Random(42);
	private static int[] rPlace; // place observee
	private static double[] rPoids, rCorde, rCote, rHcp;

	// ==================== Main ====================
	public static void main(String[] args) throws IOException {
		args = new String[] { "/Users/francoissoudant/Documents/workspace/turf/Courses.csv", //
				"/Users/francoissoudant/Documents/workspace/turf/Partants.csv", //
				"--sep", ",", "--sweep", //
				"--holdout", "0.10", //
				"--export-features", "features.csv" };
		String sep = ";", outPath = "ratings.csv";
		double holdout = 0.10;
		boolean sweep = false;
		String featuresPath = null;
		final List<String> files = new ArrayList<>();
		for (int i = 0; i < args.length; i++)
			switch (args[i]) {
				case "--sep" -> sep = args[++i];
				case "--out" -> outPath = args[++i];
				case "--holdout" -> holdout = Double.parseDouble(args[++i]);
				case "--sweep" -> sweep = true;
				case "--export-features" -> featuresPath = args[++i];
				default -> files.add(args[i]);
			}
		if (files.size() < 2) {
			System.err.println("Usage: java ThurstonePipeline2 courses.csv partants.csv "
					+ "[--sep ,] [--holdout 0.10] [--sweep] [--out ratings.csv]");
			System.exit(1);
		}
		charger(files.get(0), files.get(1), sep);
		System.out.printf("Base : %d courses, %d partants, %d chevaux, %d entraineurs, %d jockeys, %d hippodromes%n%n",
				nRaces, nRunners, nameH.size(), nameT.size(), nameJ.size(), nameHippo.size());
		final List<P> configs = new ArrayList<>();
		if (sweep)
			// Sweep cible : TEMPERATURE sigPred x VITESSE eta.
			// - sigPred eleve (2.5-6) : aplatit les probas sur-confiantes (le
			// LL
			// etait bloque a ~2.2 par les gagnants a p~1e-6).
			// - eta plus faible (0.10) : limite l'inflation de l'amplitude des
			// theta cumulee sur 20 ans.
			for (final double sp : new double[] { 1.5, 2.5, 4.0, 6.0 })
				for (final double eta : new double[] { 0.30, 0.10 })
					configs.add(new P(eta, 1.0, sp, 0.03, 0.999, 0.50, 0.15, 0.25, 0.0, 0.02, 0.008, 0.35, -0.2));
		else
			configs.add(P.defaut());
		System.out.printf("%-58s %9s %8s %8s | %9s %8s %8s | %9s %8s %8s %8s%n", "Parametres", "LogLoss", "Top-1",
				"Top-3", "LL-marche", "Top1-mkt", "Top3-mkt", "LL-mod/mkt", "T1-mod/mkt", "T3-mod/mkt", "nMkt");
		System.out.println("-".repeat(160));
		P bestP = null;
		Metrics bestM = null;
		final boolean withFeatures = featuresPath != null;
		for (final P p : configs) {
			final Etat e = new Etat(nameH.size(), nameT.size(), nameJ.size(), nameHippo.size(), p.biasDebut());
			if (withFeatures) {
				featuresOut = new PrintWriter(new BufferedWriter(new OutputStreamWriter(
						Files.newOutputStream(Paths.get(featuresPath)), StandardCharsets.UTF_8)));
				featuresOut.println("date;typeCourse;hippodrome;cheval;entraineur;jockey;corde;poids;hcp;cote;"
						+ "thetaH;thetaT;thetaJ;specH;sigmaH;varH;nH;pModele;pMarche;residuLog;place");
			}
			final Metrics m = run(e, p, holdout, 200);
			if (withFeatures) {
				featuresOut.flush();
				featuresOut.close();
				featuresOut = null;
			}
			System.out.printf("%-58s %9.4f %7.1f%% %7.1f%% | %9.4f %7.1f%% %7.1f%% | %9.4f %7.1f%% %7.1f%% %8d%n", p,
					m.logLoss(), 100 * m.top1(), 100 * m.top3(), m.mktLogLoss(), 100 * m.mktTop1(), 100 * m.mktTop3(),
					m.modLLmkt(), 100 * m.modTop1mkt(), 100 * m.modTop3mkt(), m.nMkt());
			System.out.printf(
					"    -> Blend optimal : alpha=%.1f  LL-blend=%.4f  " + "(marche seul=%.4f, modele seul=%.4f)%n",
					m.bestAlpha(), m.blendLL(), m.mktLogLoss(), m.modLLmkt());
			System.out.printf("    -> Calibration parimutuel : gamma=%.2f  LL=%.4f  "
					+ "(gamma=1.0 = marche brut = LL nMkt: %d)%n", m.bestGamma(), m.gammaLL(), m.nMkt());
			if (bestM == null || m.logLoss() < bestM.logLoss()) {
				bestM = m;
				bestP = p;
			}
		}
		System.out.println("\nMeilleure config : " + bestP);
		final Etat e = new Etat(nameH.size(), nameT.size(), nameJ.size(), nameHippo.size(), bestP.biasDebut());
		run(e, bestP, 0.0, 0);
		exporter(e, outPath);
		System.out.println("Ratings exportes vers " + outPath);
	}

	private static void addEnt(final double[] theta, final double[] var, final int i, final double surprise,
			final double coef, final P p) {
		// surprise NEGATIVE = defaite du duel : le theta descend.
		theta[i] += p.eta() * coef * surprise;
	}

	// ==================== Chargement ====================
	private static void charger(final String coursesCsv, final String partantsCsv, final String sep)
			throws IOException {
		final Map<String, long[]> raceInfo = new HashMap<>(1_000_000); // date,
																		// type,
																		// hippo
		try (BufferedReader br = Files.newBufferedReader(Paths.get(coursesCsv), StandardCharsets.UTF_8)) {
			String line = br.readLine();
			while ((line = br.readLine()) != null) {
				final String[] f = line.split(sep);
				final long date = parseDay(f[1]);
				int type = 0;
				try {
					type = Integer.parseInt(f[2].trim());
				} catch (final Exception _) {
				}
				final int hippo = id(idHippo, nameHippo, f[3]);
				// f[4] = Course.distance (distance theorique de la course, en
				// m)
				final long dist = f.length > 4 && !f[4].isBlank() ? Long.parseLong(f[4].trim()) : 0;
				raceInfo.put(f[0], new long[] { date, type, hippo, dist });
			}
		}
		final List<long[]> races = new ArrayList<>(600_000); // debut, date,
																// type,
		// hippo
		final List<int[]> run = new ArrayList<>(5_000_000); // h,t,j,place
		final List<double[]> w = new ArrayList<>(5_000_000); // poids, corde,
																// cote
		try (BufferedReader br = Files.newBufferedReader(Paths.get(partantsCsv), StandardCharsets.UTF_8)) {
			String line = br.readLine();
			String cur = null;
			int idx = 0;
			long[] ri = null; // info de la course courante (date, type, hippo,
								// dist)
			while ((line = br.readLine()) != null) {
				final String[] f = line.split(sep);
				if (cur == null || !f[0].equals(cur)) {
					cur = f[0];
					ri = raceInfo.get(cur);
					races.add(new long[] { idx, ri[1], ri[2], ri[0], ri[3] }); // +
																				// distCourse
				}
				run.add(new int[] { id(idH, nameH, f[1]), id(idT, nameT, f[2]), id(idJ, nameJ, f[3]),
						parsePlace(f[4]) });
				final double poids = f.length > 5 && !f[5].isBlank() ? Double.parseDouble(f[5].trim()) : POIDS_REF;
				final double corde = f.length > 6 && !f[6].isBlank() ? Double.parseDouble(f[6].trim()) : 0;
				final double cote = f.length > 7 && !f[7].isBlank() ? Double.parseDouble(f[7].trim()) : 0;
				// Participation.distance = distance reellement courue (recul
				// inclus).
				// Handicap = distance courue - distance de la course (recul en
				// metres).
				final double distPart = f.length > 8 && !f[8].isBlank() ? Double.parseDouble(f[8].trim()) : 0;
				final double hcp = Math.max(0, distPart - ri[3]); // ri = [date,
																	// type,
				// hippo,
				// distCourse]
				w.add(new double[] { poids, corde, cote, hcp });
				idx++;
			}
		}
		nRaces = races.size();
		nRunners = run.size();
		raceStart = new int[nRaces + 1];
		raceDay = new long[nRaces];
		raceType = new int[nRaces];
		raceHippo = new int[nRaces];
		raceCordeMoy = new double[nRaces];
		rH = new int[nRunners];
		rT = new int[nRunners];
		rJ = new int[nRunners];
		rPlace = new int[nRunners];
		rPoids = new double[nRunners];
		rCorde = new double[nRunners];
		rCote = new double[nRunners];
		rHcp = new double[nRunners];
		for (int r = 0; r < nRaces; r++) {
			final long[] ri = races.get(r);
			raceStart[r] = (int) ri[0];
			raceDay[r] = ri[3];
			raceType[r] = (int) ri[1];
			raceHippo[r] = (int) ri[2];
		}
		raceStart[nRaces] = nRunners;
		for (int i = 0; i < nRunners; i++) {
			final int[] rr = run.get(i);
			final double[] ww = w.get(i);
			rH[i] = rr[0];
			rT[i] = rr[1];
			rJ[i] = rr[2];
			rPlace[i] = rr[3];
			rPoids[i] = ww[0];
			rCorde[i] = ww[1];
			rCote[i] = ww[2];
			rHcp[i] = ww[3];
		}
		// corde moyenne par course (reference relative de l'effet corde)
		for (int r = 0; r < nRaces; r++) {
			double s = 0;
			int c = 0;
			for (int k = raceStart[r]; k < raceStart[r + 1]; k++)
				if (rCorde[k] > 0) {
					s += rCorde[k];
					c++;
				}
			raceCordeMoy[r] = c > 0 ? s / c : 0;
		}
	}

	private static void decay(final double[] theta, final double[] var, final long[] last, final int i, final long day,
			final P p) {
		final long d = Math.max(0, day - last[i]);
		if (last[i] > 0 && d > 0) {
			final double g = Math.pow(p.gamma(), d);
			theta[i] = MU + g * (theta[i] - MU);
			var[i] = Math.min(S0 * S0, var[i] + (1 - g * g));
		}
		last[i] = day;
	}

	/**
	 * Duel : surprise SIGNEE (+ pour le devant, - pour le domme), repartie
	 * entre theta global (1-wSpec) et specialite (wSpec).
	 */
	private static void duel(final double[] tG, final double[] vG, final double[] sSpec, final double[] vSpec,
			final int i, final int ty, final double surprise, final double part, final P p) {
		final double shrink = vG[i] / (vG[i] + p.sigmaPop() * p.sigmaPop());
		addEnt(tG, vG, i, surprise, part * (1 - p.wSpec()) * shrink, p);
		final double shrinkS = vSpec[ty] / (vSpec[ty] + p.sigmaPop() * p.sigmaPop());
		sSpec[ty] += p.eta() * part * p.wSpec() * shrinkS * surprise;
	}

	// ==================== Export ====================
	private static void exporter(final Etat e, final String path) throws IOException {
		try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(Paths.get(path), StandardCharsets.UTF_8))) {
			pw.println("type;id;thetaGlobal;sCross;sHaies;sPlat;sSteeple;sTrotAttele;sTrotMonte;var;n;sigmaForme");
			for (int i = 0; i < e.nh; i++) {
				final double mr = e.nH[i] > 0 ? e.residus2[i] / e.nH[i] : 1.0;
				pw.printf("H;%s;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%d;%.4f%n", nameH.get(i), e.tH[i], e.sH[i][0],
						e.sH[i][1], e.sH[i][2], e.sH[i][3], e.sH[i][4], e.sH[i][5], e.vH[i], e.nH[i],
						Math.sqrt(Math.max(0.49, mr)));
			}
			for (int i = 0; i < e.nt; i++)
				pw.printf("T;%s;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f%n", nameT.get(i), e.tT[i], e.sT[i][0],
						e.sT[i][1], e.sT[i][2], e.sT[i][3], e.sT[i][4], e.sT[i][5], e.vT[i]);
			for (int i = 0; i < e.nj; i++)
				pw.printf("J;%s;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f%n", nameJ.get(i), e.tJ[i], e.sJ[i][0],
						e.sJ[i][1], e.sJ[i][2], e.sJ[i][3], e.sJ[i][4], e.sJ[i][5], e.vJ[i]);
			for (int i = 0; i < e.nhp; i++)
				pw.printf("P;%s;%.4f%n", nameHippo.get(i), e.tHp[i]);
		}
	}

	/**
	 * Une ligne par participation du hold-out (races avec cotes) : le dataset
	 * pour apprendre le RESIDU ln(pModele) - ln(pMarche) avec un modele
	 * supervise.
	 */
	private static void exporterParticipation(final Etat e, final int r, final int debut, final int fin,
			final double[] pw, final double[] pm) {
		for (int i = 0; i < fin - debut; i++) {
			final int k = debut + i, h = rH[k];
			final double mr = e.nH[h] > 0 ? e.residus2[h] / e.nH[h] : 1.0;
			featuresOut.printf(Locale.ROOT,
					"%d;%d;%d;%s;%s;%s;%.0f;%.1f;%.1f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%.4f;%d;%.4f;%.4f;%.4f;%d%n",
					raceDay[r], raceType[r], raceHippo[r], nameH.get(h), nameT.get(rT[k]), nameJ.get(rJ[k]), rCorde[k],
					rPoids[k], rHcp[k], rCote[k], e.tH[h], e.tT[rT[k]], e.tJ[rJ[k]], e.sH[h][raceType[r]],
					Math.sqrt(Math.max(1.0, mr)), e.vH[h], e.nH[h], pw[i], pm[i],
					Math.log(Math.max(1e-12, pw[i]) / Math.max(1e-12, pm[i])), rPlace[k]);
		}
	}

	private static double gauss() {
		double u1, u2;
		do
			u1 = RNG.nextDouble();
		while (u1 <= 1e-12);
		u2 = RNG.nextDouble();
		return Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
	}

	private static int id(final Map<String, Integer> m, final List<String> names, final String s) {
		return m.computeIfAbsent(s, _ -> {
			names.add(s);
			return names.size() - 1;
		});
	}

	/**
	 * Ordre connu entre deux partants ? Convention de la base : place 1..n =
	 * placé, 100 = non placé, 0 (null CSV) = éliminé.
	 *
	 * @return +1 si a finit devant b, -1 si b devant a, 0 si l'ordre est
	 *         inconnu. - placé vs placé : comparaison des places - placé vs non
	 *         placé : le placé devant - placé vs éliminé : le placé devant -
	 *         non placé vs éliminé : inconnu (on ne sait pas si l'éliminé
	 *         aurait battu le NP) - NP vs NP / él. vs él. : inconnu
	 */
	private static int ordreConnu(final int pa, final int pb) {
		final boolean aPl = pa > 0 && pa < 100; // placé
		final boolean bPl = pb > 0 && pb < 100;
		if (aPl && bPl)
			return Integer.compare(pb, pa) > 0 ? 1 : pa == pb ? 0 : -1;
		if (aPl && !bPl)
			return 1;
		if (!aPl && bPl)
			return -1;
		return 0;
	}

	/**
	 * Retourne un nombre de JOURS (epoch day), indispensable pour que le decay
	 * gamma^(dJours) soit exact (sinon "20260101-20251231"=8870 -> reset
	 * annuel). Formats acceptes : - epoch SECONDES (SQLite Unix time,
	 * ~1e9..2e9) -> /86400 - epoch MILLISECONDES (~1e12..2e12) -> /86400000 -
	 * entier YYYYMMDD (20251231) -> LocalDate.toEpochDay()
	 */
	private static long parseDay(String s) {
		s = s.trim().replace("-", "").replace("/", "").split(" ")[0].split("T")[0];
		long v;
		try {
			v = Long.parseLong(s);
		} catch (final NumberFormatException e) {
			// "2025-12-31" -> "20251231"
			s = s.replace("-", "").replace("/", "");
			v = Long.parseLong(s.substring(0, 8));
		}
		if (v >= 100_000_000_000L)
			return v / 86_400_000L; // millisecondes
		if (v >= 1_000_000_000L)
			return v / 86_400L; // secondes (SQLite)
		// entier YYYYMMDD
		return java.time.LocalDate.of((int) (v / 10000), (int) (v / 100 % 100), (int) (v % 100)).toEpochDay();
	}

	/**
	 * place : 1..n = place, 100 = non placé, vide/null = éliminé -> encodé 0.
	 */
	private static int parsePlace(final String s) {
		if (s == null || s.isBlank() || s.trim().equalsIgnoreCase("null"))
			return 0;
		return Integer.parseInt(s.trim());
	}

	// ==================== Stats ====================
	private static double Phi(final double x) {
		final double t = 1.0 / (1.0 + 0.2316419 * Math.abs(x));
		final double poly = t
				* (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
		final double cdf = 1 - poly * Math.exp(-x * x / 2) / Math.sqrt(2 * Math.PI);
		return x >= 0 ? cdf : 1 - cdf;
	}

	/** Probas implicites du marche : p_i = (1/cote_i) normalisee. */
	private static double[] probasMarche(final int debut, final int fin) {
		final int n = fin - debut;
		final double[] pm = new double[n];
		double sum = 0;
		for (int i = 0; i < n; i++) {
			pm[i] = rCote[debut + i] > 1.0 ? 1.0 / rCote[debut + i] : 0;
			sum += pm[i];
		}
		if (sum <= 0)
			return null;
		for (int i = 0; i < n; i++)
			pm[i] /= sum;
		return pm;
	}

	/**
	 * Probabilites de victoire par l'approximation de CLARKE (1983) : p_i ∝
	 * prod_{j != i} Phi( (theta_i - theta_j) / sqrt(si^2 + sj^2) ) Produit des
	 * probabilites de duel gagne. Analytique : AUCUN bruit MC (avec 200 sims,
	 * les gagnants a faible proba sortaient a p=0 -> -ln(1e-9) = -20 de
	 * penalite, qui expliquait le log-loss bloque a ~2.2 malgre un bon
	 * classement).
	 */
	private static double[] probasVictoire(final Etat e, final int race, final int debut, final int fin, final P p,
			final int nSims) {
		final int n = fin - debut;
		final double[] pWin = new double[n];
		final double[] th = new double[n], sig2 = new double[n];
		for (int i = 0; i < n; i++) {
			final int h = rH[debut + i];
			th[i] = thetaEff(e, debut + i, race, p);
			final double mr = e.nH[h] > 0 ? e.residus2[h] / e.nH[h] : 1.0;
			sig2[i] = p.sigPred() * p.sigPred() * Math.max(1.0, mr) + e.vH[h];
		}
		for (int i = 0; i < n; i++) {
			double logp = 0;
			for (int j = 0; j < n; j++) {
				if (i == j)
					continue;
				final double pr = Phi((th[i] - th[j]) / Math.sqrt(sig2[i] + sig2[j]));
				logp += Math.log(Math.max(pr, 1e-12));
			}
			pWin[i] = Math.exp(logp); // produit des duels gagnes
		}
		// normalisation (Clarke est une approximation du rang 1)
		double sum = 0;
		for (final double v : pWin)
			sum += v;
		if (sum <= 0) {
			Arrays.fill(pWin, 1.0 / n);
			return pWin;
		}
		for (int i = 0; i < n; i++)
			pWin[i] /= sum;
		return pWin;
	}

	private static Metrics run(final Etat e, final P p, final double holdout, final int nSims) {
		final int split = (int) (nRaces * (1 - holdout));
		double ll = 0, mll = 0, llM = 0;
		int t1 = 0, t3 = 0, mt1 = 0, mt3 = 0, nBt = 0, nMkt = 0, t1M = 0, t3M = 0;
		// Blend modele x marche : ln p = a*ln(pModele) + (1-a)*ln(pMarche),
		// teste pour a = 0.0, 0.1, ... 1.0 (a=0 : marche seul ; a=1 : modele
		// seul)
		final double[] llBlend = new double[11];
		// Biais favori-outsider du parimutuel : recalibration en puissance
		// p_i^gamma / somme p^gamma. gamma < 1 aplatit (les outsiders
		// sur-paries
		// du parimutuel voient leur proba remonter). Teste gamma dans
		// {0.7..1.0}
		final double[] gammas = { 0.70, 0.80, 0.85, 0.90, 0.95, 1.00 };
		final double[] llGamma = new double[gammas.length];
		for (int r = 0; r < nRaces; r++) {
			final int debut = raceStart[r], fin = raceStart[r + 1];
			final long day = raceDay[r];
			for (int k = debut; k < fin; k++) {
				decay(e.tH, e.vH, e.lH, rH[k], day, p);
				decay(e.tT, e.vT, e.lT, rT[k], day, p);
				decay(e.tJ, e.vJ, e.lJ, rJ[k], day, p);
			}
			if (r >= split && fin - debut >= 3) {
				final int n = fin - debut;
				int winIdx = -1;
				for (int i = 0; i < n; i++)
					if (rPlace[debut + i] == 1) {
						winIdx = i;
						break;
					}
				final double[] pw = probasVictoire(e, r, debut, fin, p, nSims);
				final double[] pm = probasMarche(debut, fin);
				if (winIdx >= 0) {
					ll -= Math.log(Math.max(1e-9, pw[winIdx]));
					final Integer[] ord = new Integer[n];
					for (int i = 0; i < n; i++)
						ord[i] = i;
					Arrays.sort(ord, (x, y) -> Double.compare(pw[y], pw[x]));
					for (int q = 0; q < n; q++)
						if (ord[q] == winIdx) {
							if (q == 0)
								t1++;
							if (q < 3)
								t3++;
							break;
						}
					if (pm != null && rCote[debut + winIdx] > 1.0) {
						// Benchmark marche : ne compter QUE les courses ou le
						// vainqueur a une cote valide (sinon -ln(1e-9) = -20
						// ou division par nBt complet biaisaient LL-marche).
						mll -= Math.log(Math.max(1e-9, pm[winIdx]));
						Arrays.sort(ord, (x, y) -> Double.compare(pm[y], pm[x]));
						for (int q = 0; q < n; q++)
							if (ord[q] == winIdx) {
								if (q == 0)
									mt1++;
								if (q < 3)
									mt3++;
								break;
							}
						// Metriques du MODELE sur le MEME sous-ensemble : duel
						// equitable
						llM -= Math.log(Math.max(1e-9, pw[winIdx]));
						Arrays.sort(ord, (x, y) -> Double.compare(pw[y], pw[x]));
						for (int q = 0; q < n; q++)
							if (ord[q] == winIdx) {
								if (q == 0)
									t1M++;
								if (q < 3)
									t3M++;
								break;
							}
						// ---- Calibration parimutuel (gamma) ----
						for (int g = 0; g < gammas.length; g++) {
							double sum = 0;
							final double[] pg = new double[n];
							for (int i = 0; i < n; i++) {
								pg[i] = Math.pow(Math.max(1e-12, pm[i]), gammas[g]);
								sum += pg[i];
							}
							if (sum > 0)
								llGamma[g] -= Math.log(Math.max(1e-12, pg[winIdx] / sum));
						}
						// ---- Export des features (dataset ML, si active) ----
						if (featuresOut != null)
							exporterParticipation(e, r, debut, fin, pw, pm);
						nMkt++;
						// ---- Blend : accumulate le LL de chaque alpha ----
						for (int a = 0; a <= 10; a++) {
							final double w = a / 10.0;
							double sum = 0;
							final double[] pb = new double[n];
							for (int i = 0; i < n; i++) {
								pb[i] = Math.exp(w * Math.log(Math.max(1e-12, pw[i]))
										+ (1 - w) * Math.log(Math.max(1e-12, pm[i])));
								sum += pb[i];
							}
							if (sum > 0)
								llBlend[a] -= Math.log(Math.max(1e-12, pb[winIdx] / sum));
						}
					}
					nBt++;
				}
			}
			updateCourse(e, r, debut, fin, p);
			if ((r + 1) % 100_000 == 0)
				System.err.println("... " + (r + 1) + "/" + nRaces);
		}
		// Les metriques marche sont moyennees sur leur propre denominateur nMkt
		// Meilleur alpha du blend (a=0 : marche seul ; a=1 : modele seul)
		int bestA = 0;
		for (int a = 1; a <= 10; a++)
			if (llBlend[a] < llBlend[bestA])
				bestA = a;
		final double blendLL = llBlend[bestA] / Math.max(1, nMkt);
		// Meilleur gamma parimutuel (gamma<1 aplatit les probas marche)
		int bestG = 0;
		for (int g = 1; g < gammas.length; g++)
			if (llGamma[g] < llGamma[bestG])
				bestG = g;
		final double gammaLL = llGamma[bestG] / Math.max(1, nMkt);
		return new Metrics(ll / Math.max(1, nBt), t1 / (double) Math.max(1, nBt), t3 / (double) Math.max(1, nBt),
				mll / Math.max(1, nMkt), mt1 / (double) Math.max(1, nMkt), mt3 / (double) Math.max(1, nMkt), nBt,
				llM / Math.max(1, nMkt), t1M / (double) Math.max(1, nMkt), t3M / (double) Math.max(1, nMkt), nMkt,
				bestA / 10.0, blendLL, gammas[bestG], gammaLL);
	}

	/** Force effective d'un partant k (offset global). */
	private static double thetaEff(final Etat e, final int k, final int race, final P p) {
		final int h = rH[k], t = rT[k], j = rJ[k], hip = raceHippo[race], ty = raceType[race];
		return e.tH[h] + e.sH[h][ty] + e.tT[t] + e.sT[t][ty] + e.tJ[j] + e.sJ[j][ty] + e.tHp[hip]
				- p.lambdaPoids() * (rPoids[k] - POIDS_REF) - p.coefCorde() * (rCorde[k] - raceCordeMoy[race])
				- p.coefHandicap() * rHcp[k];
	}

	// ==================== Mise a jour d'une course ====================
	private static void updateCourse(final Etat e, final int race, final int debut, final int fin, final P p) {
		final int n = fin - debut;
		if (n < 2)
			return;
		final int ty = raceType[race];
		for (int a = 0; a < n; a++)
			for (int b = 0; b < n; b++) {
				final int ka = debut + a, kb = debut + b;
				if (ordreConnu(rPlace[ka], rPlace[kb]) <= 0)
					continue; // ordre inconnu -> pas de duel
				final int ha = rH[ka], hb = rH[kb];
				final double var = 2 * p.sigmaPop() * p.sigmaPop() + e.vH[ha] + e.vH[hb];
				final double z = (thetaEff(e, ka, race, p) - thetaEff(e, kb, race, p)) / Math.sqrt(var);
				final double pr = Phi(z), surprise = 1 - pr;
				// Mise a jour "facon Elo" : le mouvement est proportionnel a la
				// surprise O(1), PAS au gradient probit pdf(z)/sqrt(var)
				// (O(0.1))
				// qui rendait l'apprentissage ~100x trop lent.
				duel(e.tH, e.vH, e.sH[ha], e.vsH[ha], ha, ty, +surprise, p.partH(), p);
				duel(e.tH, e.vH, e.sH[hb], e.vsH[hb], hb, ty, -surprise, p.partH(), p);
				duel(e.tT, e.vT, e.sT[rT[ka]], e.vsT[rT[ka]], rT[ka], ty, +surprise, p.partT(), p);
				duel(e.tT, e.vT, e.sT[rT[kb]], e.vsT[rT[kb]], rT[kb], ty, -surprise, p.partT(), p);
				duel(e.tJ, e.vJ, e.sJ[rJ[ka]], e.vsJ[rJ[ka]], rJ[ka], ty, +surprise, p.partJ(), p);
				duel(e.tJ, e.vJ, e.sJ[rJ[kb]], e.vsJ[rJ[kb]], rJ[kb], ty, -surprise, p.partJ(), p);
				addEnt(e.tHp, e.vHp, raceHippo[race], +surprise, p.partHippo(), p);
				e.residus2[ha] += surprise * surprise;
				e.residus2[hb] += surprise * surprise;
			}
		final double info = Math.min(1.0, n / 3.0) / (p.sigmaPop() * p.sigmaPop());
		for (int k = debut; k < fin; k++) {
			e.vH[rH[k]] = 1.0 / (1.0 / e.vH[rH[k]] + info);
			e.vsH[rH[k]][ty] = 1.0 / (1.0 / e.vsH[rH[k]][ty] + info);
			e.vT[rT[k]] = 1.0 / (1.0 / e.vT[rT[k]] + info * 2);
			e.vsT[rT[k]][ty] = 1.0 / (1.0 / e.vsT[rT[k]][ty] + info * 2);
			e.vJ[rJ[k]] = 1.0 / (1.0 / e.vJ[rJ[k]] + info * 2);
			e.vsJ[rJ[k]][ty] = 1.0 / (1.0 / e.vsJ[rJ[k]][ty] + info * 2);
			if (e.nH[rH[k]]++ == 0)
				e.nH[rH[k]] = 1; // (decompte des participations)
		}
	}
}