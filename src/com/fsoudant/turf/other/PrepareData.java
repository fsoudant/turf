package com.fsoudant.turf.other;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class PrepareData {
	// ============================================================
	// 1. MODÈLE : une ligne par (course, cheval)
	// ============================================================
	static class Participation {
		// --- Features calculées ---
		int age;
		// --- Brutes ---
		int anneeNaissance;
		long chevalId;
		Double corde; // nullable
		Double cordeRel;
		Double cote; // nullable
		int coteManquante;
		// --- Clés ---
		long courseId;
		LocalDate date;
		double distance, allocation;
		double ecartEloMax, ecartEloMoy;
		double eloCheval, eloJockey, eloEntraineur;
		String fer; // nullable : "non","devant","derriere","total"
		double forme3, forme5;
		// --- Label ---
		int gain;
		double gainsCheval, gainsJockey, gainsEntraineur;
		long jockeyId, entraineurId, hippodromeId;
		int joursDepuisCourse;
		double logGainsCheval, logGainsJockey, logGainsEntraineur;
		int nbCoursesCarriere;
		// --- Features relatives (par course) ---
		int nbPartants;
		double pctGains;
		int place; // 0 = non classé
		Double poids; // nullable
		double probaCoteNorm;
		int rangElo;
		String sexe; // "M", "F", "H"
		int sexeCode, deferreCode;
		double tauxVictoireCarriere;
		String typeCourse; // "plat", "trot_attele", ...
	}

	// ============================================================
	// 7. SPLIT TEMPOREL
	// ============================================================
	record Split(List<Participation> train, List<Participation> test) {
	}

	// ============================================================
	// 8. EXPORT CSV POUR LIGHTGBM
	// ============================================================
	static final String[] FEATURE_COLS = { "age", "sexe", "deferre", "elo_cheval", "elo_jockey", "elo_entraineur",
			"log_gains_cheval", "log_gains_jockey", "log_gains_entraineur", "forme_3", "forme_5", "jours_depuis_course",
			"nb_courses_carriere", "taux_victoire_carriere", "nb_partants", "distance", "allocation", "rang_elo",
			"ecart_elo_max", "ecart_elo_moy", "pct_gains", "corde_rel", "proba_cote_norm", "cote_manquante",
			// type_course encodé en entier (LightGBM peut le traiter en
			// catégoriel)
			"type_course_code" };

	// ============================================================
	// 9. PIPELINE COMPLET
	// ============================================================
	public static void main(final String[] args) throws IOException {
		final Path input = Path.of("participations.csv");
		final Path outDir = Path.of("lightgbm_data");
		Files.createDirectories(outDir);
		System.out.println("Chargement...");
		final List<Participation> rows = loadCsv(input);
		System.out.println("Lignes chargées : " + rows.size());
		System.out.println("Features brutes...");
		computeRawFeatures(rows);
		System.out.println("Features glissantes (forme)...");
		computeRollingFeatures(rows);
		System.out.println("Tri par (date, course)...");
		sortByDateThenCourse(rows);
		System.out.println("Features relatives par course...");
		computeRelativeFeatures(rows);
		System.out.println("Split temporel...");
		final LocalDate cutoff = LocalDate.of(2023, 1, 1);
		final Split split = temporalSplit(rows, cutoff);
		// Important : re-trier et reconstruire group APRÈS le split
		sortByDateThenCourse(split.train());
		sortByDateThenCourse(split.test());
		final int[] gTrain = buildGroup(split.train());
		final int[] gTest = buildGroup(split.test());
		System.out.printf("Train : %d lignes, %d courses%n", split.train().size(), gTrain.length);
		System.out.printf("Test  : %d lignes, %d courses%n", split.test().size(), gTest.length);
		System.out.println("Export CSV...");
		exportCsv(split.train(), outDir.resolve("train.csv"));
		exportCsv(split.test(), outDir.resolve("test.csv"));
		exportGroup(gTrain, outDir.resolve("train.group"));
		exportGroup(gTest, outDir.resolve("test.group"));
		System.out.println("Terminé. Fichiers dans " + outDir);
	}

	static void append(final StringBuilder sb, final Object v) {
		if (v != null)
			sb.append(v);
		sb.append(',');
	}

	// ============================================================
	// 6. GROUP : nombre de partants par course, dans l'ordre
	// ============================================================
	static int[] buildGroup(final List<Participation> sortedRows) {
		final List<Integer> g = new ArrayList<>();
		int i = 0;
		while (i < sortedRows.size()) {
			final long cid = sortedRows.get(i).courseId;
			int j = i;
			while (j < sortedRows.size() && sortedRows.get(j).courseId == cid)
				j++;
			g.add(j - i);
			i = j;
		}
		return g.stream().mapToInt(Integer::intValue).toArray();
	}

	// ============================================================
	// 3. FEATURES CHEVAL + CONTEXTE (brutes)
	// ============================================================
	static void computeRawFeatures(final List<Participation> rows) {
		for (final Participation p : rows) {
			p.age = p.date.getYear() - p.anneeNaissance;
			p.sexeCode = switch (p.sexe) {
				case "M" -> 0;
				case "F" -> 1;
				default -> 2; // hongre
			};
			p.deferreCode = switch (p.fer == null ? "non" : p.fer) {
				case "devant" -> 1;
				case "derriere" -> 2;
				case "total" -> 3;
				default -> 0;
			};
			p.logGainsCheval = Math.log1p(p.gainsCheval);
			p.logGainsJockey = Math.log1p(p.gainsJockey);
			p.logGainsEntraineur = Math.log1p(p.gainsEntraineur);
			p.coteManquante = p.cote == null ? 1 : 0;
		}
	}

	static void computeRelativeFeatures(final List<Participation> rows) {
		// On parcourt les lignes (déjà triées par date, course)
		// et on traite course par course.
		int i = 0;
		while (i < rows.size()) {
			final long courseId = rows.get(i).courseId;
			int j = i;
			while (j < rows.size() && rows.get(j).courseId == courseId)
				j++;
			final List<Participation> course = rows.subList(i, j);
			final int n = course.size();
			// nbPartants
			for (final Participation p : course)
				p.nbPartants = n;
			// --- Rang Elo (1 = meilleur, method="min") ---
			final List<Participation> sortedByElo = new ArrayList<>(course);
			sortedByElo.sort((a, b) -> Double.compare(b.eloCheval, a.eloCheval));
			double eloPrec = Double.NaN;
			int rangPrec = 0;
			for (int k = 0; k < n; k++) {
				final double e = sortedByElo.get(k).eloCheval;
				final int rang = k > 0 && e == eloPrec ? rangPrec : k + 1;
				sortedByElo.get(k).rangElo = rang;
				eloPrec = e;
				rangPrec = rang;
			}
			// --- Max, moyenne, somme gains ---
			final double maxElo = course.stream().mapToDouble(p -> p.eloCheval).max().orElse(0);
			final double moyElo = course.stream().mapToDouble(p -> p.eloCheval).average().orElse(0);
			final double sumProbaCote = course.stream().mapToDouble(p -> p.cote == null ? 0.0 : 1.0 / p.cote).sum();
			for (final Participation p : course) {
				p.ecartEloMax = p.eloCheval - maxElo;
				p.ecartEloMoy = p.eloCheval - moyElo;
				// proba implicite de la cote, normalisée dans la course
				final double proba = p.cote == null ? 0.0 : 1.0 / p.cote;
				p.probaCoteNorm = sumProbaCote > 0 ? proba / sumProbaCote : 0.0;
				// corde relative
				if (p.corde != null && n > 1)
					p.cordeRel = (p.corde - 1.0) / (n - 1.0);
				else
					p.cordeRel = null;
			}
			// --- Percentile des gains dans la course (rank pct=True) ---
			final List<Participation> sortedByGains = new ArrayList<>(course);
			sortedByGains.sort(Comparator.comparingDouble(p -> p.gainsCheval));
			for (int k = 0; k < n; k++)
				sortedByGains.get(k).pctGains = n == 1 ? 1.0 : (double) (k + 1) / n;
			// --- Label gain ---
			for (final Participation p : course)
				p.gain = switch (p.place) {
					case 1 -> 3;
					case 2 -> 2;
					case 3 -> 1;
					default -> 0;
				};
			i = j;
		}
	}

	// ============================================================
	// 4. FEATURES DE FORME GLISSANTE (avec shift)
	// On trie par (cheval, date), puis pour chaque ligne on
	// calcule des stats sur les courses PRÉCÉDENTES uniquement.
	// ============================================================
	static void computeRollingFeatures(final List<Participation> rows) {
		// Groupe par cheval
		final Map<Long, List<Participation>> byHorse = rows.stream().collect(Collectors.groupingBy(p -> p.chevalId));
		for (final var entry : byHorse.entrySet()) {
			final List<Participation> hist = entry.getValue();
			hist.sort(Comparator.comparing(p -> p.date));
			// Historique glissant : on itère dans l'ordre chronologique
			// et on n'utilise QUE les éléments avant l'index i.
			final Deque<Integer> places3 = new ArrayDeque<>();
			final Deque<Integer> places5 = new ArrayDeque<>();
			int victoires = 0;
			LocalDate datePrec = null;
			for (int i = 0; i < hist.size(); i++) {
				final Participation p = hist.get(i);
				// forme_3 : moyenne des 3 places précédentes
				p.forme3 = places3.isEmpty() ? 0.0 : places3.stream().mapToInt(Integer::intValue).average().orElse(0.0);
				// forme_5
				p.forme5 = places5.isEmpty() ? 0.0 : places5.stream().mapToInt(Integer::intValue).average().orElse(0.0);
				// jours depuis la dernière course
				p.joursDepuisCourse = datePrec == null ? -1
						: (int) java.time.temporal.ChronoUnit.DAYS.between(datePrec, p.date);
				// carrière
				p.nbCoursesCarriere = i;
				p.tauxVictoireCarriere = i == 0 ? 0.0 : (double) victoires / i;
				// --- Mise à jour des historiques APRÈS avoir calculé
				// (c'est le shift(1) : la course courante ne compte pas) ---
				if (p.place > 0) {
					places3.addLast(p.place);
					places5.addLast(p.place);
					if (places3.size() > 3)
						places3.removeFirst();
					if (places5.size() > 5)
						places5.removeFirst();
					if (p.place == 1)
						victoires++;
				}
				datePrec = p.date;
			}
		}
	}

	static void exportCsv(final List<Participation> rows, final Path path) throws IOException {
		try (BufferedWriter bw = Files.newBufferedWriter(path)) {
			// En-tête : features + label
			bw.write(String.join(",", FEATURE_COLS));
			bw.write(",gain\n");
			for (final Participation p : rows) {
				bw.write(toCsvLine(p));
				bw.write(',' + Integer.toString(p.gain));
				bw.write('\n');
			}
		}
	}

	static void exportGroup(final int[] group, final Path path) throws IOException {
		try (BufferedWriter bw = Files.newBufferedWriter(path)) {
			for (int i = 0; i < group.length; i++) {
				bw.write(Integer.toString(group[i]));
				if (i < group.length - 1)
					bw.write('\n');
			}
		}
	}

	// ============================================================
	// 2. CHARGEMENT (exemple CSV, à adapter à ta base)
	// ============================================================
	static List<Participation> loadCsv(final Path path) throws IOException {
		final List<Participation> rows = new ArrayList<>();
		try (BufferedReader br = Files.newBufferedReader(path)) {
			String line = br.readLine(); // header
			while ((line = br.readLine()) != null) {
				if (line.isBlank())
					continue;
				final String[] f = line.split(",", -1);
				final Participation p = new Participation();
				p.courseId = Long.parseLong(f[0]);
				p.date = LocalDate.parse(f[1]);
				p.chevalId = Long.parseLong(f[2]);
				p.anneeNaissance = Integer.parseInt(f[3]);
				p.sexe = f[4];
				p.typeCourse = f[5];
				p.eloCheval = parseDoubleOr(f[6], 1500.0);
				p.eloJockey = parseDoubleOr(f[7], 1500.0);
				p.eloEntraineur = parseDoubleOr(f[8], 1500.0);
				p.gainsCheval = parseDoubleOr(f[9], 0.0);
				p.gainsJockey = parseDoubleOr(f[10], 0.0);
				p.gainsEntraineur = parseDoubleOr(f[11], 0.0);
				p.place = Integer.parseInt(f[12]);
				p.cote = parseNullableDouble(f[13]);
				p.corde = parseNullableDouble(f[14]);
				p.poids = parseNullableDouble(f[15]);
				p.fer = f[16].isBlank() ? null : f[16];
				p.jockeyId = Long.parseLong(f[17]);
				p.entraineurId = Long.parseLong(f[18]);
				p.hippodromeId = Long.parseLong(f[19]);
				p.distance = parseDoubleOr(f[20], 0.0);
				p.allocation = parseDoubleOr(f[21], 0.0);
				rows.add(p);
			}
		}
		return rows;
	}

	static double parseDoubleOr(final String s, final double def) {
		if (s == null || s.isBlank())
			return def;
		try {
			return Double.parseDouble(s);
		} catch (final Exception e) {
			return def;
		}
	}

	static Double parseNullableDouble(final String s) {
		if (s == null || s.isBlank())
			return null;
		try {
			return Double.parseDouble(s);
		} catch (final Exception e) {
			return null;
		}
	}

	// ============================================================
	// 5. TRI PAR (date, course) + FEATURES RELATIVES PAR COURSE
	// Indispensable : LightGBM veut les lignes contiguës par course
	// ============================================================
	static void sortByDateThenCourse(final List<Participation> rows) {
		rows.sort(Comparator.comparing((final Participation p) -> p.date).thenComparingLong(p -> p.courseId));
	}

	static Split temporalSplit(final List<Participation> rows, final LocalDate cutoff) {
		final List<Participation> train = new ArrayList<>();
		final List<Participation> test = new ArrayList<>();
		for (final Participation p : rows)
			if (p.date.isBefore(cutoff))
				train.add(p);
			else
				test.add(p);
		// Vérifier qu'aucune course n'est à cheval sur le cutoff
		final Set<Long> trainCourses = train.stream().map(p -> p.courseId).collect(Collectors.toSet());
		final Set<Long> testCourses = test.stream().map(p -> p.courseId).collect(Collectors.toSet());
		trainCourses.retainAll(testCourses);
		if (!trainCourses.isEmpty())
			throw new IllegalStateException("Courses présentes dans train ET test : " + trainCourses.size());
		return new Split(train, test);
	}

	static String toCsvLine(final Participation p) {
		final StringBuilder sb = new StringBuilder();
		append(sb, p.age);
		append(sb, p.sexeCode);
		append(sb, p.deferreCode);
		append(sb, p.eloCheval);
		append(sb, p.eloJockey);
		append(sb, p.eloEntraineur);
		append(sb, p.logGainsCheval);
		append(sb, p.logGainsJockey);
		append(sb, p.logGainsEntraineur);
		append(sb, p.forme3);
		append(sb, p.forme5);
		append(sb, p.joursDepuisCourse);
		append(sb, p.nbCoursesCarriere);
		append(sb, p.tauxVictoireCarriere);
		append(sb, p.nbPartants);
		append(sb, p.distance);
		append(sb, p.allocation);
		append(sb, p.rangElo);
		append(sb, p.ecartEloMax);
		append(sb, p.ecartEloMoy);
		append(sb, p.pctGains);
		append(sb, p.cordeRel); // peut être null -> champ vide
		append(sb, p.probaCoteNorm);
		append(sb, p.coteManquante);
		append(sb, typeCourseCode(p.typeCourse));
		sb.setLength(sb.length() - 1); // enlever la dernière virgule
		return sb.toString();
	}

	static int typeCourseCode(final String t) {
		return switch (t) {
			case "plat" -> 0;
			case "trot_attele" -> 1;
			case "trot_monte" -> 2;
			case "haies" -> 3;
			case "steeple_chase" -> 4;
			case "cross" -> 5;
			default -> 6;
		};
	}
}
