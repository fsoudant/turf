package com.fsoudant.turf.diag;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fsoudant.turf.Statique;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;

/**
 * Utilitaire de diagnostic Elo avec export CSV. Produit deux fichiers : 1.
 * elo_courbes.csv : une ligne par (cheval, discipline, n° course) 2.
 * elo_statistiques.csv : une ligne par cheval (résumé) Ouvrables dans Excel /
 * LibreOffice / Python (pandas).
 */
public class EloDiagnosticCsv {
	// ============================================================
	// Configuration
	// ============================================================
	static class HistoriqueElo {
		long chevalId;
		String chevalNom;
		List<LigneCourbe> lignes = new ArrayList<>();
		byte typeCourseId;

		HistoriqueElo(final long chevalId, final String chevalNom, final byte typeCourseId) {
			this.chevalId = chevalId;
			this.chevalNom = chevalNom;
			this.typeCourseId = typeCourseId;
		}

		int eloFinal() {
			return lignes.isEmpty() ? 0 : lignes.get(lignes.size() - 1).elo;
		}

		int eloMax() {
			return lignes.stream().mapToInt(l -> l.elo).max().orElse(0);
		}

		int eloMin() {
			return lignes.stream().mapToInt(l -> l.elo).min().orElse(0);
		}

		int nbCourses() {
			return lignes.size();
		}

		int tempsConvergence() {
			if (lignes.isEmpty())
				return -1;
			final int cible = (int) Math.ceil(SEUIL_CONVERGENCE * eloFinal());
			for (int i = 0; i < lignes.size(); i++)
				if (lignes.get(i).elo >= cible)
					return i + 1;
			return -1;
		}
	}

	static class LigneCourbe {
		String dateCourse; // ISO
		int elo;
		int numeroCourse; // 1, 2, 3, ...
		int place; // 1..N, 100, ou -1 si null (disqualifié)
	}

	// @formatter:off
	/** Fichiers de sortie. */
	private static final int MIN_COURSES = 15;
	private static final Path FICHIER_COURBES = Path.of("elo_courbes.csv");
	private static final Path FICHIER_STATS = Path.of("elo_statistiques.csv");
	// @formatter:on
	
	// ============================================================
	// Structure de données
	// ============================================================
	private static final int NB_CHEVAUX = 200;
	private static final double SEUIL_CONVERGENCE = 0.90;
	// ============================================================
	// Point d'entrée
	// ============================================================

	public static void main(final String[] args) throws Exception {
		Statique.connect();
		System.out.println("=== Diagnostic Elo (export CSV) ===");
		System.out.println();
		// 1. Sélection des chevaux
		System.out.println("Sélection de " + NB_CHEVAUX + " chevaux (min " + MIN_COURSES + " courses)...");
		final List<Long> chevauxIds = selectionnerChevaux(NB_CHEVAUX, MIN_COURSES);
		System.out.println("  → " + chevauxIds.size() + " chevaux retenus");
		System.out.println();
		// 2. Chargement des historiques
		System.out.println("Chargement des historiques...");
		final List<HistoriqueElo> historiques = new ArrayList<>();
		for (final Long id : chevauxIds)
			historiques.addAll(chargerHistoriques(id));
		historiques.removeIf(h -> h.nbCourses() < MIN_COURSES);
		System.out.println("  → " + historiques.size() + " historiques retenus");
		System.out.println();
		// 3. Export des courbes
		System.out.println("Export des courbes → " + FICHIER_COURBES);
		exporterCourbes(historiques);
		// 4. Export des statistiques
		System.out.println("Export des statistiques → " + FICHIER_STATS);
		exporterStatistiques(historiques);
		// 5. Affichage d'un résumé console
		afficherResume(historiques);
		System.out.println();
		System.out.println("Terminé.");
		System.out.println();
		System.out.println("Pour visualiser dans Excel :");
		System.out.println("  - Ouvrir " + FICHIER_COURBES);
		System.out.println("  - Sélectionner les données");
		System.out.println("  - Insertion > Graphique > Courbes");
		System.out.println();
		System.out.println("Pour visualiser dans Python :");
		System.out.println("  import pandas as pd, matplotlib.pyplot as plt");
		System.out.println("  df = pd.read_csv('" + FICHIER_COURBES + "')");
		System.out.println("  for (cheval, disc), g in df.groupby(['cheval_nom', 'discipline']):");
		System.out.println("      plt.plot(g['numero_course'], g['elo'], label=f'{cheval} ({disc})')");
		System.out.println("  plt.legend(); plt.show()");
	}
	// ============================================================
	// Export des courbes (format long)
	// ============================================================

	private static void afficherResume(final List<HistoriqueElo> historiques) {
		System.out.println("=== Résumé ===");
		System.out.println();
		if (historiques.isEmpty()) {
			System.out.println("Aucun historique valide.");
			return;
		}
		// Statistiques Elo après 1, 5, 10 courses, et final
		final IntSummaryStatistics s1 = historiques.stream().filter(h -> h.nbCourses() >= 1)
				.mapToInt(h -> h.lignes.get(0).elo).summaryStatistics();
		final IntSummaryStatistics s5 = historiques.stream().filter(h -> h.nbCourses() >= 5)
				.mapToInt(h -> h.lignes.get(4).elo).summaryStatistics();
		final IntSummaryStatistics s10 = historiques.stream().filter(h -> h.nbCourses() >= 10)
				.mapToInt(h -> h.lignes.get(9).elo).summaryStatistics();
		final IntSummaryStatistics sFinal = historiques.stream().mapToInt(HistoriqueElo::eloFinal).summaryStatistics();
		System.out.printf("Elo après 1ère course  : moy=%.1f, médiane=%.1f, min=%d, max=%d%n", s1.getAverage(),
				mediane(historiques, 1), s1.getMin(), s1.getMax());
		System.out.printf("Elo après 5e course    : moy=%.1f, médiane=%.1f, min=%d, max=%d%n", s5.getAverage(),
				mediane(historiques, 5), s5.getMin(), s5.getMax());
		System.out.printf("Elo après 10e course   : moy=%.1f, médiane=%.1f, min=%d, max=%d%n", s10.getAverage(),
				mediane(historiques, 10), s10.getMin(), s10.getMax());
		System.out.printf("Elo final              : moy=%.1f, médiane=%.1f, min=%d, max=%d%n", sFinal.getAverage(),
				medianeFinale(historiques), sFinal.getMin(), sFinal.getMax());
		// Temps de convergence
		final List<Integer> temps = historiques.stream().map(HistoriqueElo::tempsConvergence).filter(t -> t > 0)
				.sorted().collect(Collectors.toList());
		if (!temps.isEmpty()) {
			System.out.println();
			System.out.printf("Temps de convergence (médiane) : %d courses%n", temps.get(temps.size() / 2));
			// Verdict
			final int mediane = temps.get(temps.size() / 2);
			if (mediane < 10)
				System.out.println("✅ Convergence rapide : Elo initial = 0 est tenable.");
			else if (mediane < 15) {
				System.out.println("⚠️  Convergence moyenne : un bonus K sur les premières");
				System.out.println("   courses améliorerait le comportement.");
			} else {
				System.out.println("❌ Convergence lente : Elo initial = 0 est problématique.");
				System.out.println("   Envisager une constante (1500) ou un bonus K plus fort.");
			}
		}
	}
	// ============================================================
	// Export des statistiques (une ligne par historique)
	// ============================================================

	private static List<HistoriqueElo> chargerHistoriques(final long chevalId)
			throws IOException, ApplicationException {
		// Requête : toutes les participations du cheval, avec Elo, place, date
		final String sql = "SELECT p.eloCheval, c.typecourse_uid, ch.nom, c.dateCourse, p.place "
				+ "FROM participation p "
				+ "JOIN course c ON p.course_dateCourse = c.dateCourse AND p.course_rc = c.rc "
				+ "JOIN cheval ch ON p.cheval_uid = ch.uid "
				+ "WHERE p.cheval_uid = ?1  AND p.eloCheval IS NOT NULL AND p.eloCheval > 0 "
				+ "ORDER BY c.typecourse_uid, c.dateCourse, c.rc";
		// --- À REMPLACER par ton exécution SQL ---
		final CollectionSet<Key> ks = ObjetPersistant.execute("com.fsoudant.turf", sql, new Object[] { chevalId }, -1);
		final Map<Byte, HistoriqueElo> parDiscipline = new LinkedHashMap<>();
		for (final Key k : ks) {
			final Integer elo = (Integer) k.get(0);
			final Byte typeCourse = ((Number) k.get(1)).byteValue();
			final String nom = (String) k.get(2);
			final java.sql.Date date = new java.sql.Date(((Long) k.get(3)).longValue());
			final Integer place = (Integer) k.get(4);
			//
			final HistoriqueElo h = parDiscipline.computeIfAbsent(typeCourse, t -> new HistoriqueElo(chevalId, nom, t));
			final LigneCourbe l = new LigneCourbe();
			l.numeroCourse = h.lignes.size() + 1;
			l.elo = elo;
			l.dateCourse = date.toString();
			l.place = place == null ? -1 : place;
			h.lignes.add(l);
		}
		return new ArrayList<>(parDiscipline.values());
	}

	/** Échappe les virgules et guillemets pour le CSV. */
	private static String echapperCsv(final String s) {
		if (s == null)
			return "";
		if (s.contains(",") || s.contains("\"") || s.contains("\n"))
			return "\"" + s.replace("\"", "\"\"") + "\"";
		return s;
	}
	// ============================================================
	// Résumé console
	// ============================================================

	private static void exporterCourbes(final List<HistoriqueElo> historiques) throws IOException {
		try (BufferedWriter bw = Files.newBufferedWriter(FICHIER_COURBES)) {
			// En-tête
			bw.write("cheval_id,cheval_nom,discipline,numero_course,date_course,elo,place");
			bw.newLine();
			for (final HistoriqueElo h : historiques) {
				final String discipline = nomDiscipline(h.typeCourseId);
				for (final LigneCourbe l : h.lignes) {
					bw.write(String.format("%d,%s,%s,%d,%s,%d,%d", h.chevalId, echapperCsv(h.chevalNom), discipline,
							l.numeroCourse, l.dateCourse, l.elo, l.place));
					bw.newLine();
				}
			}
		}
	}

	private static void exporterStatistiques(final List<HistoriqueElo> historiques) throws IOException {
		try (BufferedWriter bw = Files.newBufferedWriter(FICHIER_STATS)) {
			// En-tête
			bw.write("cheval_id,cheval_nom,discipline,nb_courses," + "elo_1,elo_5,elo_10,elo_final,elo_max,elo_min,"
					+ "temps_convergence,gain_total");
			bw.newLine();
			for (final HistoriqueElo h : historiques) {
				bw.write(String.format("%d,%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d", h.chevalId, echapperCsv(h.chevalNom),
						nomDiscipline(h.typeCourseId), h.nbCourses(), getEloAt(h, 1), getEloAt(h, 5), getEloAt(h, 10),
						h.eloFinal(), h.eloMax(), h.eloMin(), h.tempsConvergence(), h.eloFinal() - getEloAt(h, 1) // gain
																													// total
																													// depuis
																													// la
																													// 1ère
																													// course
				));
				bw.newLine();
			}
		}
	}

	/**
	 * Elo à la n-ième course (1-indexé), ou -1 si l'historique est trop court.
	 */
	private static int getEloAt(final HistoriqueElo h, final int n) {
		if (h.lignes.size() < n)
			return -1;
		return h.lignes.get(n - 1).elo;
	}
	// ============================================================
	// Helpers
	// ============================================================

	private static double mediane(final List<HistoriqueElo> hist, final int n) {
		final List<Integer> valeurs = hist.stream().filter(h -> h.nbCourses() >= n).map(h -> h.lignes.get(n - 1).elo)
				.sorted().collect(Collectors.toList());
		if (valeurs.isEmpty())
			return 0;
		return valeurs.get(valeurs.size() / 2);
	}

	private static double medianeFinale(final List<HistoriqueElo> hist) {
		final List<Integer> valeurs = hist.stream().map(HistoriqueElo::eloFinal).sorted().collect(Collectors.toList());
		if (valeurs.isEmpty())
			return 0;
		return valeurs.get(valeurs.size() / 2);
	}
	// ============================================================
	// À ADAPTER à ton ORM
	// ============================================================

	private static String nomDiscipline(final byte type) {
		return switch (type) {
			case 0 -> "Cross";
			case 1 -> "Haies";
			case 2 -> "Plat";
			case 3 -> "Steeple";
			case 4 -> "TrotAttele";
			case 5 -> "TrotMonte";
			default -> "?";
		};
	}

	private static List<Long> selectionnerChevaux(final int n, final int minCourses)
			throws IOException, ApplicationException {
		// Requête : chevaux ayant au moins minCourses participations
		final String sql = "SELECT cheval_uid FROM participation join course on (course_dateCourse =course.dateCourse and course_rc = course.rc )"
				+ " WHERE courue = 1 GROUP BY cheval_uid HAVING COUNT(*) >= ?1 ORDER BY RANDOM() LIMIT ?2";
		// --- À REMPLACER par ton exécution SQL ---
		final CollectionSet<Key> ks = ObjetPersistant.execute("com.fsoudant.turf", sql, new Object[] { minCourses, n },
				-1);
		final List<Long> ids = new ArrayList<>();
		for (final Key k : ks)
			ids.add((Long) k.get(0));
		return ids;
	}
}