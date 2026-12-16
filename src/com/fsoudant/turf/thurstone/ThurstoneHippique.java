package com.fsoudant.turf.thurstone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Prototype complet : modèle de Thurstone (probit rangé) pour courses
 * hippiques. - Simulation de courses : P_i = theta_i + eps_i, eps_i ~ N(0,
 * sigma_i^2) - Mise à jour ONLINE (façon Elo, par paires du classement) -
 * Estimation OFFLINE par maximum de vraisemblance (quadrature de Gauss-Hermite)
 * - Prédiction des probabilités de victoire et du top-3 (Monte Carlo) Usage :
 * javac ThurstoneHippique.java && java ThurstoneHippique
 */
public class ThurstoneHippique {
	// ------------------------------------------------------------------
	// Petites utils statistiques (sans dépendance externe)
	// ------------------------------------------------------------------
	/**
	 * Cheval : force latente theta, écart-type de forme sigma, rating courant.
	 */
	record Horse(String name, double thetaVraie, double sigmaForme) {
		@Override
		public String toString() {
			return name;
		}
	}

	/**
	 * Résultat d'une course : classement observé (index des chevaux, du 1er au
	 * dernier).
	 */
	record Race(int[] classement) {
	}

	static final int Q = 24; // nombre de nœuds de quadrature
	// ------------------------------------------------------------------
	// Modèle
	// ------------------------------------------------------------------
	static final Random RNG = new Random(42);
	static final double[] WH = new double[Q]; // poids
	static final double[] XH = new double[Q]; // abscisses
	// ------------------------------------------------------------------
	// 1) Mise à jour ONLINE (Thurstone-Mosteller "façon Elo")
	// ------------------------------------------------------------------
	static {
		// nœuds/poids de Gauss-Hermite "physiciens" (rangés, 24 nœuds)
		final double[][] gh = gaussHermite(Q);
		System.arraycopy(gh[0], 0, XH, 0, Q);
		System.arraycopy(gh[1], 0, WH, 0, Q);
	}
	// ------------------------------------------------------------------
	// 2) Estimation OFFLINE par ML (plackett-luce probit, Gauss-Hermite)
	// ------------------------------------------------------------------

	public static void main(final String[] args) {
		// --- Pension de 8 chevaux : forces vraies (cachées) + inconstance ---
		final List<Horse> champ = List.of(new Horse("Aubane", 1.20, 0.8), // favori
				// régulier
				new Horse("Bravo Zulu", 0.95, 0.6), new Horse("Caline", 0.70, 1.4), // douée
																					// mais
																					// fantaisiste
				new Horse("Diamant Noir", 0.45, 0.9), new Horse("Eclair", 0.20, 1.1),
				new Horse("Farandole", -0.10, 0.7), new Horse("Gavroche", -0.40, 1.0), new Horse("Harmonie", -0.70, 0.8) // outsider
		);
		final int N = champ.size();
		final double[] sigma2 = new double[N];
		for (int i = 0; i < N; i++)
			sigma2[i] = champ.get(i).sigmaForme() * champ.get(i).sigmaForme();
		System.out.println("=== Modèle de Thurstone (probit rangé) - courses hippiques ===\n");
		System.out.printf("%-12s %8s %8s%n", "Cheval", "theta*", "sigma");
		for (final Horse h : champ)
			System.out.printf("%-12s %8.2f %8.2f%n", h.name(), h.thetaVraie(), h.sigmaForme());
		// --- Simuler 300 courses de 6 à 8 partants, tirés au hasard ---
		final List<Race> courses = new ArrayList<>();
		for (int c = 0; c < 300; c++) {
			final int taille = 4 + RNG.nextInt(5);
			final int[] partants = IntStream.range(0, N).boxed().sorted(Comparator.comparingInt(_ -> RNG.nextInt()))
					.limit(taille).mapToInt(Integer::intValue).toArray();
			courses.add(new Race(simulerCourse(champ, partants)));
		}
		System.out.println("\n" + courses.size() + " courses simulées.\n");
		// --- A) Ratings ONLINE (façon Elo) ---
		final double[] thetaOnline = new double[N];
		final double eta = 0.05;
		for (final Race r : courses)
			updateOnline(thetaOnline, sigma2, r.classement(), eta);
		System.out.println("--- Ratings online (Thurstone-Mosteller, eta=" + eta + ") ---");
		classement(thetaOnline, champ);
		// --- B) Estimation ML offline ---
		final double[] thetaML = new double[N];
		ajusterML(thetaML, sigma2, courses, 60, 0.35);
		System.out.println("\n--- Estimation ML (Gauss-Hermite, 60 itérations) ---");
		classement(thetaML, champ);
		// --- C) Prédiction sur la prochaine course (tous partants) ---
		final int[] partants = IntStream.range(0, N).toArray();
		final double[][] pr = probabilitiesGains(thetaML, sigma2, partants, 100_000);
		System.out.println("\n--- Prédictions (Monte Carlo 100k, tous partants) ---");
		System.out.printf("%-12s %12s %12s%n", "Cheval", "P(victoire)", "P(top-3)");
		final Integer[] ord = IntStream.range(0, N).boxed().sorted((a, b) -> Double.compare(pr[0][b], pr[0][a]))
				.toArray(Integer[]::new);
		for (final int i : ord)
			System.out.printf("%-12s %11.1f%% %11.1f%%%n", champ.get(i).name(), 100 * pr[0][i], 100 * pr[1][i]);
		System.out.println("\n(theta* = force latente vraie utilisée pour la simulation)");
	}

	/**
	 * Montée de gradient avec normalisation moyenne fixe (le modèle est
	 * invariant par translation).
	 */
	static void ajusterML(final double[] theta, final double[] sigma2, final List<Race> courses, final int iterations,
			final double pas) {
		final double[] grad = new double[theta.length];
		for (int it = 0; it < iterations; it++) {
			Arrays.fill(grad, 0);
			for (final Race r : courses) {
				final double[] g = new double[theta.length];
				logVraisemblance(theta, sigma2, r.classement(), g);
				for (int h = 0; h < theta.length; h++)
					grad[h] += g[h];
			}
			// recentrage (invariance par translation)
			double moy = 0;
			int cnt = 0;
			for (int h = 0; h < theta.length; h++)
				if (theta[h] != 0 || seen(theta, h, courses)) {
					moy += grad[h];
					cnt++;
				}
			if (cnt > 0)
				moy /= cnt;
			for (int h = 0; h < theta.length; h++)
				if (seen(theta, h, courses))
					theta[h] += pas * (grad[h] - moy) / courses.size();
		}
	}

	static void classement(final double[] theta, final List<Horse> champ) {
		final Integer[] ord = IntStream.range(0, theta.length).boxed()
				.sorted((a, b) -> Double.compare(theta[b], theta[a])).toArray(Integer[]::new);
		System.out.printf("%-6s %-12s %10s %10s%n", "Rang", "Cheval", "theta_est", "theta*");
		int r = 1;
		for (final int i : ord)
			System.out.printf("%-6d %-12s %10.3f %10.2f%n", r++, champ.get(i).name(), theta[i],
					champ.get(i).thetaVraie());
	}

	/** Échantillon gaussien (méthode de Box-Muller). */
	static double gauss() {
		double u1, u2;
		do
			u1 = RNG.nextDouble();
		while (u1 <= 1e-12);
		u2 = RNG.nextDouble();
		return Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
	}

	/**
	 * Nœuds et poids de Gauss-Hermite via la méthode de Golub-Welsch
	 * (tridiagonale).
	 */
	static double[][] gaussHermite(final int n) {
		final double[] alpha = new double[n], beta = new double[n];
		for (int i = 0; i < n; i++) {
			alpha[i] = 0;
			beta[i] = i == 0 ? Math.sqrt(Math.PI) : i / 2.0;
		}
		final double[] d = new double[n], e = new double[n - 1];
		for (int i = 0; i < n; i++) {
			d[i] = alpha[i];
			if (i < n - 1)
				e[i] = Math.sqrt(beta[i + 1]);
		}
		// Jacobi tridiagonale symétrique -> valeurs/vecteurs propres (QL
		// implicite, n petit)
		final double[][] V = new double[n][n];
		for (int i = 0; i < n; i++)
			V[i][i] = 1; // identité : colonnes = vecteurs propres
		tqlra(d, e, V, n);
		final double[] nodes = new double[n], weights = new double[n];
		for (int i = 0; i < n; i++) {
			nodes[i] = d[i];
			weights[i] = beta[0] * V[0][i] * V[0][i];
		}
		// tri par nœud croissant
		final Integer[] ord = IntStream.range(0, n).boxed().toArray(Integer[]::new);
		Arrays.sort(ord, Comparator.comparingDouble(i -> nodes[i]));
		final double[] x2 = new double[n], w2 = new double[n];
		for (int r = 0; r < n; r++) {
			x2[r] = nodes[ord[r]];
			w2[r] = weights[ord[r]];
		}
		return new double[][] { x2, w2 };
	}

	/**
	 * Vraisemblance du classement complet (modèle probit rangé), un facteur par
	 * position : L_k = integrale phi(z) * prod_{j>k} Phi( (theta_ik -
	 * theta_ij)/sqrt(s2k+s2j) + z ) dz évaluée par quadrature de Gauss-Hermite.
	 * Retourne aussi le gradient par rapport à chaque theta.
	 */
	static double logVraisemblance(final double[] theta, final double[] sigma2, final int[] classement,
			final double[] gradient) {
		final int n = classement.length;
		Arrays.fill(gradient, 0);
		double logL = 0;
		for (int k = 0; k < n - 1; k++) {
			final int hk = classement[k];
			final double sk = Math.sqrt(sigma2[hk]);
			final double[] sd = new double[n - k - 1];
			final int[] hj = new int[n - k - 1];
			int c = 0;
			for (int j = k + 1; j < n; j++) {
				hj[c] = classement[j];
				sd[c++] = Math.sqrt(sigma2[hk] + sigma2[classement[j]]);
			}
			double Lk = 0;
			final double[] dLk = new double[theta.length];
			for (int q = 0; q < Q; q++) {
				// changement de variable : z = sqrt(2) * x (Hermite
				// "physiciens")
				final double z = Math.sqrt(2) * XH[q];
				final double w = WH[q] * Math.exp(XH[q] * XH[q]) / Math.sqrt(Math.PI);
				double prod = 1;
				final double[] dprod = new double[theta.length];
				for (int j = 0; j < sd.length; j++) {
					final double arg = (theta[hk] - theta[hj[j]]) / sd[j] + sk * z / sd[j];
					final double pj = phi(arg);
					prod *= pj;
					final double dphi = Math.exp(-arg * arg / 2) / Math.sqrt(2 * Math.PI);
					dprod[hk] += dphi / sd[j] * (prod / Math.max(pj, 1e-300));
					dprod[hj[j]] -= dphi / sd[j] * (prod / Math.max(pj, 1e-300));
				}
				Lk += w * prod;
				for (int h = 0; h < theta.length; h++)
					dLk[h] += w * dprod[h];
			}
			Lk = Math.max(Lk, 1e-300);
			logL += Math.log(Lk);
			for (int h = 0; h < theta.length; h++)
				gradient[h] += dLk[h] / Lk;
		}
		return logL;
	}

	/** CDF normale standard (approximation d'Abramowitz & Stegun 7.1.26). */
	static double phi(final double x) {
		final double t = 1.0 / (1.0 + 0.2316419 * Math.abs(x));
		final double poly = t
				* (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
		// P(X<=x) = 1 - pdf(x) * poly (approximation à 7,5e-8 près)
		final double cdf = 1 - poly * Math.exp(-x * x / 2.0) / Math.sqrt(2 * Math.PI);
		return x >= 0 ? cdf : 1.0 - cdf;
	}

	static double[][] probabilitiesGains(final double[] theta, final double[] sigma2, final int[] partants,
			final int nSims) {
		final double[] win = new double[theta.length];
		final double[] top3 = new double[theta.length];
		for (int s = 0; s < nSims; s++) {
			final double[] perf = new double[partants.length];
			for (int k = 0; k < partants.length; k++)
				perf[k] = theta[partants[k]] + Math.sqrt(sigma2[partants[k]]) * gauss();
			final Integer[] ord = IntStream.range(0, partants.length).boxed().toArray(Integer[]::new);
			Arrays.sort(ord, (a, b) -> Double.compare(perf[b], perf[a]));
			win[partants[ord[0]]] += 1.0 / nSims;
			for (int p = 0; p < Math.min(3, partants.length); p++)
				top3[partants[ord[p]]] += 1.0 / nSims;
		}
		return new double[][] { win, top3 };
	}

	/** Le cheval h a-t-il couru au moins une fois ? */
	static boolean seen(final double[] theta, final int h, final List<Race> courses) {
		for (final Race r : courses)
			for (final int c : r.classement())
				if (c == h)
					return true;
		return false;
	}
	// ------------------------------------------------------------------
	// 3) Prédiction (Monte Carlo) : probabilité de victoire et top-3
	// ------------------------------------------------------------------

	/**
	 * Simule une course : performance = theta + bruit gaussien (variance par
	 * cheval).
	 *
	 * @return le classement observé (indices triés par performance
	 *         décroissante)
	 */
	static int[] simulerCourse(final List<Horse> field, final int[] partants) {
		final double[] perf = new double[partants.length];
		for (int k = 0; k < partants.length; k++) {
			final Horse h = field.get(partants[k]);
			perf[k] = h.thetaVraie() + h.sigmaForme() * gauss();
		}
		final Integer[] idx = IntStream.range(0, partants.length).boxed().toArray(Integer[]::new);
		Arrays.sort(idx, (a, b) -> Double.compare(perf[b], perf[a]));
		final int[] out = new int[partants.length];
		for (int k = 0; k < partants.length; k++)
			out[k] = partants[idx[k]];
		return out;
	}
	// ------------------------------------------------------------------
	// Démonstration
	// ------------------------------------------------------------------

	/**
	 * QL implicite pour matrice tridiagonale symétrique (d = diag, e =
	 * sous-diag, V vecteurs).
	 */
	static void tqlra(final double[] d, final double[] e, final double[][] V, final int n) {
		final double[] e2 = new double[n];
		System.arraycopy(e, 0, e2, 0, n - 1);
		for (int l = 0; l < n; l++) {
			int iter = 0, m;
			do {
				for (m = l; m < n - 1; m++) {
					final double dd = Math.abs(d[m]) + Math.abs(d[m + 1]);
					if (Math.abs(e2[m]) <= 1e-15 * dd)
						break;
				}
				if (m != l) {
					if (iter++ == 50)
						break;
					double g = (d[l + 1] - d[l]) / (2 * e2[l]);
					double r = Math.hypot(g, 1);
					g = d[m] - d[l] + e2[l] / (g + Math.signum(g) * r);
					double s = 1, c = 1, p = 0;
					int i;
					for (i = m - 1; i >= l; i--) {
						double f = s * e2[i];
						final double b = c * e2[i];
						r = Math.hypot(f, g);
						e2[i + 1] = r;
						if (r == 0) {
							d[i + 1] -= p;
							e2[m] = 0;
							break;
						}
						s = f / r;
						c = g / r;
						g = d[i] - p;
						r = (d[i + 1] - g) * s + 2 * c * b;
						p = s * r;
						d[i + 1] = g + p;
						g = c * r - b;
						for (int k = 0; k < n; k++) {
							f = V[k][i + 1];
							V[k][i + 1] = s * V[k][i] + c * f;
							V[k][i] = c * V[k][i] - s * f;
						}
					}
					if (r == 0 && i >= l)
						continue;
					d[l] -= p;
					e2[l] = g;
					e2[m] = 0;
				}
			} while (m != l);
		}
	}

	/**
	 * Pour chaque paire (i devant j) du classement, i a "gagné" le duel 1-0.
	 * Mise à jour par gradient : theta_i += eta * (gains_i - gainsAttendus_i)
	 * Pr(i > j) = Phi( (theta_i - theta_j) / (sigma_i^2 + sigma_j^2)^0.5 )
	 */
	static void updateOnline(final double[] theta, final double[] sigma2, final int[] classement, final double eta) {
		final int n = classement.length;
		final double[] gains = new double[theta.length];
		final double[] attendus = new double[theta.length];
		for (int a = 0; a < n; a++)
			for (int b = a + 1; b < n; b++) {
				final int i = classement[a], j = classement[b];
				final double sd = Math.sqrt(sigma2[i] + sigma2[j]);
				final double p = phi((theta[i] - theta[j]) / sd);
				gains[i] += 1; // i est devant j -> victoire réelle
				attendus[i] += p; // victoire attendue
				attendus[j] += 1 - p;
			}
		for (int h = 0; h < theta.length; h++)
			if (gains[h] > 0 || attendus[h] > 0)
				theta[h] += eta * (gains[h] - attendus[h]);
	}
}