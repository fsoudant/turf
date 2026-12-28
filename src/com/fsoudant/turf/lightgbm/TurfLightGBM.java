package com.fsoudant.turf.lightgbm;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.fsoudant.turf.Course;
import com.fsoudant.turf.Participation;
import com.fsoudant.turf.Statique;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Tools;
import com.microsoft.ml.lightgbm.PredictionType;

import io.github.metarank.lightgbm4j.LGBMBooster;
import io.github.metarank.lightgbm4j.LGBMDataset;
import io.github.metarank.lightgbm4j.LGBMException;

/**
 * @author francoissoudant Créé le 21 déc. 2026
 */
/**
 * @author francoissoudant Créé le 21 déc. 2026
 */
public class TurfLightGBM {
	private static final int[][] results = new int[15][15];
	private LGBMBooster booster;
	private java.sql.Date dateDebut;
	private java.sql.Date dateFin;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:34:39
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param args
	 */
	@SuppressWarnings("unused")
	public static void main(final String[] args) {
		final boolean load = true;
		try {
			// =====================================================
			// 1) Charger les courses pour l'entraînement
			// =====================================================
			Statique.connect();
			final TurfLightGBM turfGbm = new TurfLightGBM();
			turfGbm.dateDebut = Tools.getSqlDate(2018, 1, 1); // 2018
			turfGbm.dateFin = Tools.getSqlDate(2024, 12, 31);
			System.out.println("Courses d'entraînement : "
					+ Course.getNbCourses(turfGbm.dateDebut, turfGbm.dateFin, true) + " du "
					+ Tools.dateToString(turfGbm.dateDebut, null) + " au " + Tools.dateToString(turfGbm.dateFin, null));
			//
			final java.sql.Date dateDebutValid = Tools.getSqlDate(2025, 1, 1);
			final java.sql.Date dateFinValid = Tools.getSqlDate(2026, 6, 30);
			final CollectionSet<Course> coursesValid = Course.getCourses(dateDebutValid, dateFinValid, true);
			System.out.println("Courses de validation  : " + coursesValid.size() + " du "
					+ Tools.dateToString(dateDebutValid, null) + " au " + Tools.dateToString(dateFinValid, null));
			/**
			 * Création ou Chargement du Modèle
			 */
			if (load)
				turfGbm.loadBooster();
			else
				turfGbm.makeBooster(coursesValid);
			/**
			 * Validation du modèle
			 */
			// turfGbm.validation(coursesValid);
			turfGbm.validationQwen(coursesValid);
			/**
			 * prédiction sur de nouvelles courses
			 */
			if (false)
				turfGbm.prediction(Tools.getSqlDate(2026, 1, 1), Tools.getSqlDate(2026, 12, 31));
		} catch (final Exception e) {
			e.printStackTrace();
		} finally {
			ObjetPersistant.deconnect();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:34:45
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param args
	 */
	@SuppressWarnings("unused")
	public static void main1(final String[] args) {
		try {
			// =====================================================
			// 1) Charger les courses pour l'entraînement
			// =====================================================
			Statique.connect();
			final java.sql.Date dateDebut = Tools.getSqlDate(2018, 1, 1); // 2018
			final java.sql.Date dateFin = Tools.getSqlDate(2024, 12, 31);
			Course.getCourses(dateDebut, dateFin, true);
			System.out.println("Courses d'entraînement : " + Course.getNbCourses(dateDebut, dateFin, true) + " du "
					+ Tools.dateToString(dateDebut, null) + " au " + Tools.dateToString(dateFin, null));
			//
			final java.sql.Date dateDebutValid = Tools.getSqlDate(2025, 1, 1);
			final java.sql.Date dateFinValid = Tools.getSqlDate(2025, 12, 31);
			final CollectionSet<Course> coursesValid = Course.getCourses(dateDebutValid, dateFinValid, true);
			System.out.println("Courses de validation : " + Course.getNbCourses(dateDebutValid, dateFinValid, true)
					+ " du " + Tools.dateToString(dateDebutValid, null) + " au "
					+ Tools.dateToString(dateFinValid, null));
			// =====================================================
			// 2) Construire les Dataset
			// =====================================================
			final LGBMDataset dsTrain = new DatasetBuilder(dateDebut, dateFin).getDataset(null);
			final LGBMDataset dsValid = new DatasetBuilder(coursesValid).getDataset(dsTrain);
			// =====================================================
			// 3) Paramètres LightGBM
			// =====================================================
			final String params = String.join(" ", //
					"objective=lambdarank", //
					"metric=ndcg", //
					"ndcg_eval_at=1,3,5", //
					// "label_gain=0,1,2,4,6,8,10", //
					"label_gain=0,1,2,3,4,6,8,10,12,14,16,18,20,22,24", //
					"learning_rate=0.05", //
					"num_leaves=63", //
					"min_data_in_leaf=50", //
					"feature_fraction=0.8", //
					"bagging_fraction=0.8", //
					"bagging_freq=5", //
					// "categorical_feature=19", //
					// "force_col_wise=true", //
					"verbose=1"); // 2
			// =====================================================
			// 4) Entraînement
			// =====================================================
			final LGBMBooster booster = LGBMBooster.create(dsTrain, params);
			booster.addValidData(dsValid);
			final int nIterations = 500;
			/*
			 * for (int i = 0; i < nIterations; i++) { booster.updateOneIter();
			 * if (i % 50 == 0) { System.out.println("Itération " + i); //
			 * Scores sur l'entraînement (dataset 0) final double[] trainScores
			 * = booster.getEval(0); System.out.println("  Train : " +
			 * Arrays.toString(trainScores)); // Scores sur la validation
			 * (dataset 1, ajouté via // addValidData) final double[]
			 * validScores = booster.getEval(1); System.out.println("  Valid : "
			 * + Arrays.toString(validScores)); } }
			 */
			double bestNdcg1 = -1;
			int bestIteration = 0;
			int noImprovementCount = 0;
			for (int i = 0; i < nIterations; i++) {
				booster.updateOneIter();
				final double[] validScores = booster.getEval(1);
				final double ndcg1 = validScores[0];
				// System.out.println("Itération " + i + " - NDCG@1: " + ndcg1);
				if (ndcg1 > bestNdcg1) {
					bestNdcg1 = ndcg1;
					bestIteration = i;
					noImprovementCount = 0;
				} else {
					noImprovementCount++;
					if (noImprovementCount >= 50) {
						System.out.println("Early stopping à l'itération " + i);
						System.out.println("Meilleure itération : " + bestIteration + " (NDCG@1=" + bestNdcg1 + ")");
						break;
					}
				}
			}
			// =====================================================
			// 5) Sauvegarde du modèle
			// =====================================================
			final String model = booster.saveModelToString(0, 0, LGBMBooster.FeatureImportanceType.SPLIT); // LGBMBooster.FeatureImportanceType.GAIN
			try (BufferedWriter bw = Files.newBufferedWriter(Path.of("turf_lambdarank.txt"))) {
				bw.write(model);
				bw.newLine();
			}
			System.out.println("Modèle sauvegardé.");
			/**
			 * calcul Top-1 Top-3 Top-5 ROI
			 */
			int top1Hits = 0;
			int top3Hits = 0;
			int top5Hits = 0;
			// parier si proba modèle > 1.2 × proba implicite
			final double seuilValue = 1.2;
			double totalMise = 0, totalRetour = 0;
			double totalMise1 = 0, totalRetour1 = 0;
			int nbParis = 0, nbGagnants = 0;
			int nbParis1 = 0;
			for (final Course c : coursesValid) {
				// Prédiction
				final MatrixData md = new DatasetBuilder(c).getMatrixData();
				final int nPartants = c.getParticipations().size();
				// Trouver le gagnant réel
				int winnerIdx = -1;
				for (int i = 0; i < c.getParticipations().size(); i++)
					if (c.getParticipations().get(i).getPlace() != null
							&& c.getParticipations().get(i).getPlace() == 1) {
						winnerIdx = i;
						break;
					}
				// Prédire les scores bruts
				final double[] scores = booster.predictForMat(//
						md.matrix, // matrice aplatie
						nPartants, // nb lignes
						DatasetBuilder.getnFeatures(), // colonnes
						true, // row-major
						PredictionType.C_API_PREDICT_NORMAL);
				final double[] probas = softmax(scores);
				//
				// ROI
				int preditIdx = 0;
				for (int i = 1; i < nPartants; i++)
					if (probas[i] > probas[preditIdx])
						preditIdx = i;
				final Participation predit = c.getParticipations().get(preditIdx);
				Float cote = predit.getCote();
				if (cote != null && cote > 1.0) {
					final Integer place = predit.getPlace();
					totalMise += 1.0;
					nbParis++;
					if (place != null && place == 1) {
						totalRetour += cote;
						nbGagnants++;
					}
				}
				//
				for (int i = 0; i < nPartants; i++) {
					cote = c.getParticipations().get(i).getCote();
					if (cote == null || cote < 1.01)
						continue;
					final double probaImplicite = 1.0 / cote;
					final double probaModele = probas[i];
					if (probaModele > seuilValue * probaImplicite) {
						// Pari value !
						totalMise1 += 1.0;
						nbParis1++;
						final Integer place = c.getParticipations().get(i).getPlace();
						if (place != null && place == 1)
							totalRetour1 += cote;
					}
				}
				final List<Integer> ordre = new ArrayList<>();
				for (int i = 0; i < nPartants; i++)
					ordre.add(i);
				ordre.sort((a, b) -> Double.compare(probas[b], probas[a]));
				if (ordre.get(0) == winnerIdx)
					top1Hits++;
				if (ordre.subList(0, Math.min(3, nPartants)).contains(winnerIdx))
					top3Hits++;
				if (ordre.subList(0, Math.min(5, nPartants)).contains(winnerIdx))
					top5Hits++;
			}
			final double roi = (totalRetour - totalMise) / totalMise;
			System.out.println("Paris : " + nbParis);
			System.out.println("Gagnants : " + nbGagnants + " (" + 100.0 * nbGagnants / nbParis + "%)");
			System.out.println("ROI : " + roi * 100 + " %");
			final double roi1 = (totalRetour1 - totalMise1) / totalMise1;
			System.out.println("Paris : " + nbParis1);
			// System.out.println("Gagnants : " + nbGagnants + " (" + 100.0 *
			// nbGagnants / nbParis + "%)");
			System.out.println("Pari value : " + roi1 * 100 + " %");
			System.out.println("Top-1=" + (double) top1Hits / coursesValid.size() + //
					"  Top-3=" + (double) top3Hits / coursesValid.size() + //
					"  Top-5=" + (double) top5Hits / coursesValid.size());
			// =========================================================
			// 6) Prédiction sur de nouvelles courses
			// =========================================================
			final ArrayList<Course> coursesTest = Course.getCourses(Tools.getSqlDate(2026, 1, 1),
					Tools.getSqlDate(2026, 12, 31), true);
			for (final Course c : coursesTest) {
				// Construire la matrice pour cette course seule
				final MatrixData md = new DatasetBuilder(c).getMatrixData();
				final int nPartants = c.getParticipations().size();
				// Prédire les scores bruts
				final double[] scores = booster.predictForMat(md.matrix, // matrice
						// aplatie
						nPartants, // nb lignes
						DatasetBuilder.getnFeatures(), // 24 colonnes
						true, // row-major
						PredictionType.C_API_PREDICT_NORMAL);
				// Transformer les scores en probabilités (softmax)
				final double[] probas = softmax(scores);
				// Afficher les résultats triés par probabilité décroissante
				if (false) {
					System.out.println("\n=== Course " + c.getDateCourse() + " (rc " + c.getRc() + ") ===");
					final List<Integer> ordre = new ArrayList<>();
					for (int i = 0; i < nPartants; i++)
						ordre.add(i);
					ordre.sort((a, b) -> Double.compare(probas[b], probas[a]));
					for (final int idx : ordre) {
						final Participation p = c.getParticipations().get(idx);
						System.out.printf("  %-20s  proba=%.3f  score=%.3f  place=%s%n", p.getCheval().getNom(),
								probas[idx], scores[idx], p.getPlace() == null ? "NC" : p.getPlace());
					}
				}
				makeTableau(c, probas);
			}
			for (final int[] result : results) {
				for (final int element : result)
					System.out.printf("  %-6d", element);
				System.out.println();
			}
		} catch (final Exception e) {
			e.printStackTrace();
		} finally {
			ObjetPersistant.deconnect();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:34:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param course
	 * @param probas
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private static void makeTableau(final Course course, final double[] probas)
			throws IOException, ApplicationException {
		final int nPartants = course.getParticipations().size();
		final List<Integer> ordre = new ArrayList<>();
		for (int i = 0; i < nPartants; i++)
			ordre.add(i);
		ordre.sort((a, b) -> Double.compare(probas[b], probas[a]));
		final int size = results.length - 1;
		for (int i = 0; i < nPartants; i++) {
			final Integer place = course.getParticipations().get(ordre.get(i).intValue()).getPlace();
			results[i > size ? size : i][place == null || place.intValue() > size + 1 ? size : place.intValue() - 1]++;
		}
	}

	/**
	 * affiche une barre de largeur max=width lorsque current=total
	 *
	 * @Creation date: 20 déc. 2026 22:43:50
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param current
	 * @param total
	 * @param width
	 */
	private static void printProgress(final int current, final int total, final int width) {
		if (total <= 0)
			return;
		final int boundedCurrent = Math.max(0, Math.min(current, total));
		final double ratio = (double) boundedCurrent / total;
		final int filled = (int) Math.round(ratio * width);
		final int percent = (int) (ratio * 100);
		final String bar = "=".repeat(filled) + " ".repeat(width - filled);
		System.out.print("\r[" + bar + "] " + percent + "%");
		System.out.flush();
		if (boundedCurrent == total)
			System.out.println();
	}

	/**
	 * Softmax : transforme des scores en probabilités (somme = 1)
	 *
	 * @Creation date: 21 déc. 2026 15:33:55
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @return
	 */
	private static double[] softmax(final double[] s) {
		double max = Double.NEGATIVE_INFINITY;
		for (final double v : s)
			if (v > max)
				max = v;
		final double[] e = new double[s.length];
		double sum = 0.0;
		for (int i = 0; i < s.length; i++) {
			e[i] = Math.exp(s[i] - max);
			sum += e[i];
		}
		for (int i = 0; i < s.length; i++)
			e[i] /= sum;
		return e;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:33:41
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param scores
	 * @param temperature
	 * @return
	 */
	private static double[] softmaxAvecTemperature(final double[] scores, final double temperature) {
		double max = Double.NEGATIVE_INFINITY;
		for (final double v : scores)
			if (v > max)
				max = v;
		final double[] e = new double[scores.length];
		double sum = 0.0;
		for (int i = 0; i < scores.length; i++) {
			e[i] = Math.exp((scores[i] - max) / temperature);
			sum += e[i];
		}
		for (int i = 0; i < scores.length; i++)
			e[i] /= sum;
		return e;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:10:43
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @throws IOException
	 * @throws LGBMException
	 */
	private void loadBooster() throws IOException, LGBMException {
		String model = null;
		try (BufferedReader br = Files.newBufferedReader(Path.of("turf_lambdarank.txt"))) {
			model = br.readAllAsString();
		}
		booster = LGBMBooster.loadModelFromString(model);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:33:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param coursesValid
	 * @throws LGBMException
	 * @throws ApplicationException
	 * @throws IOException
	 */
	private void makeBooster(final CollectionSet<Course> coursesValid)
			throws LGBMException, ApplicationException, IOException {
		// =====================================================
		// Construire les Dataset
		// =====================================================
		final LGBMDataset dsTrain = new DatasetBuilder(dateDebut, dateFin).getDataset(null);
		final LGBMDataset dsValid = new DatasetBuilder(coursesValid).getDataset(dsTrain);
		// =====================================================
		// Paramètres LightGBM
		// =====================================================
		final String params = String.join(" ", //
				"objective=lambdarank", //
				"metric=ndcg", //
				"ndcg_eval_at=1,3,5", //
				// "label_gain=0,1,2,3,4,6,8,10,12,14,16,18,20,22,24",
				"label_gain=0,1,2,5,10,15,25,50,100", //
				"learning_rate=0.05", //
				"num_leaves=63", //
				"min_data_in_leaf=50", //
				"feature_fraction=0.8", //
				"bagging_fraction=0.8", //
				"bagging_freq=5", //
				"categorical_feature=" + //
						DatasetBuilder.C15_SEXE + "," + //
						DatasetBuilder.C16_TYPE_FER + "," + //
						DatasetBuilder.C21_TYPE_COURSE, //
				"force_col_wise=true", //
				// "lambdarank_truncation_level=5", //
				"verbose=1"); // 2
		// =====================================================
		// Entraînement
		// =====================================================
		booster = LGBMBooster.create(dsTrain, params);
		booster.addValidData(dsValid);
		final int nIterations = 500;
		final String[] metrics = booster.getEvalNames();
		System.out.println(Arrays.toString(metrics));
		/*
		 * for (int i = 0; i < nIterations; i++) { booster.updateOneIter(); if
		 * (i % 50 == 0) { System.out.println("Itération " + i); // Scores sur
		 * l'entraînement (dataset 0) final double[] trainScores =
		 * booster.getEval(0); System.out.println("  Train : " +
		 * Arrays.toString(trainScores)); // Scores sur la validation (dataset
		 * 1, ajouté via // addValidData) final double[] validScores =
		 * booster.getEval(1); System.out.println("  Valid : " +
		 * Arrays.toString(validScores)); } }
		 */
		double bestNdcg1 = -1;
		int bestIteration = 0;
		int noImprovementCount = 0;
		for (int i = 0; i < nIterations; i++) {
			booster.updateOneIter();
			final double[] validScores = booster.getEval(1);
			final double ndcg1 = validScores[0];
			// System.out.println("Itération " + i + " - NDCG@1: " +
			// ndcg1);
			if (ndcg1 > bestNdcg1) {
				bestNdcg1 = ndcg1;
				bestIteration = i;
				noImprovementCount = 0;
			} else {
				noImprovementCount++;
				if (noImprovementCount >= 50) {
					System.out.println("Early stopping à l'itération " + i);
					System.out.println("Meilleure itération : " + bestIteration + " (NDCG@1=" + bestNdcg1 + ")");
					System.out.println(
							"NDCG@1=" + validScores[0] + "  NDCG@3=" + validScores[1] + "  NDCG@5=" + validScores[2]);
					break;
				}
			}
		}
		// =====================================================
		// Sauvegarde du modèle
		// =====================================================
		final String model = booster.saveModelToString(0, 0, LGBMBooster.FeatureImportanceType.SPLIT); // LGBMBooster.FeatureImportanceType.GAIN
		try (BufferedWriter bw = Files.newBufferedWriter(Path.of("turf_lambdarank.txt"))) {
			bw.write(model);
			bw.newLine();
		}
		System.out.println("Modèle sauvegardé.");
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:33:17
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param debTest
	 * @param finTest
	 * @throws ApplicationException
	 * @throws IOException
	 * @throws LGBMException
	 */
	private void prediction(java.sql.Date debTest, final java.sql.Date finTest)
			throws ApplicationException, IOException, LGBMException {
		for (; debTest.getTime() <= finTest.getTime(); debTest = new java.sql.Date(debTest.getTime() + Tools.JOUR))
			for (final Course c : Course.getCourses(debTest, debTest, true)) {
				// Construire la matrice pour cette course seule
				final MatrixData md = new DatasetBuilder(c).getMatrixData();
				final int nPartants = c.getParticipations().size();
				// Prédire les scores bruts
				final double[] scores = booster.predictForMat(md.matrix, // matrice
						// aplatie
						nPartants, // nb lignes
						DatasetBuilder.getnFeatures(), // 24 colonnes
						true, // row-major
						PredictionType.C_API_PREDICT_NORMAL);
				// Transformer les scores en probabilités (softmax)
				final double[] probas = softmax(scores);
				final List<Integer> ordre = new ArrayList<>();
				for (int i = 0; i < nPartants; i++)
					ordre.add(i);
				ordre.sort((a, b) -> Double.compare(probas[b], probas[a]));
				final int size = results.length - 1;
				for (int i = 0; i < nPartants; i++) {
					final Integer place = c.getParticipations().get(ordre.get(i).intValue()).getPlace();
					results[i > size ? size : i][place == null || place.intValue() > size + 1 ? size
							: place.intValue() - 1]++;
				}
			}
		for (final int[] result : results) {
			for (final int element : result)
				System.out.printf("  %-6d", element);
			System.out.println();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:31:39
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param coursesValid
	 * @throws ApplicationException
	 * @throws IOException
	 * @throws LGBMException
	 */
	private void validation(final CollectionSet<Course> coursesValid)
			throws ApplicationException, IOException, LGBMException {
		/**
		 * calcul Top-1 Top-3 Top-5 ROI
		 */
		int top1Hits = 0;
		int top3Hits = 0;
		int top5Hits = 0;
		double totalMise = 0, totalRetour = 0;
		double totalMise1 = 0, totalRetour1 = 0;
		int nbParis = 0, nbGagnants = 0;
		int nbParis1 = 0;
		//
		final int minCote = 3;
		final int maxCote = 10;
		final int minCourse = 3;
		final double temp = 0.7;
		final double seuil = 1.3;
		for (final Course course : coursesValid) {
			// Prédiction
			final MatrixData md = new DatasetBuilder(course).getMatrixData();
			final int nPartants = course.getParticipations().size();
			// Trouver le gagnant réel
			int winnerIdx = -1;
			for (int i = 0; i < course.getParticipations().size(); i++)
				if (course.getParticipations().get(i).getPlace() != null
						&& course.getParticipations().get(i).getPlace() == 1) {
					winnerIdx = i;
					break;
				}
			// Prédire les scores bruts
			final double[] scores = booster.predictForMat(//
					md.matrix, // matrice aplatie
					nPartants, // nb lignes
					DatasetBuilder.getnFeatures(), // colonnes
					true, // row-major
					PredictionType.C_API_PREDICT_NORMAL);
			final double[] probas = softmax(scores);
			final double[] probasValue = softmaxAvecTemperature(scores, temp);
			//
			// ROI
			int preditIdx = 0;
			for (int i = 1; i < nPartants; i++)
				if (probas[i] > probas[preditIdx])
					preditIdx = i;
			final Participation predit = course.getParticipations().get(preditIdx);
			Float cote = predit.getCote();
			if (cote != null && cote > 1.0) {
				final Integer place = predit.getPlace();
				totalMise += 1.0;
				nbParis++;
				if (place != null && place == 1) {
					totalRetour += cote;
					nbGagnants++;
				}
			}
			//
			//
			for (int i = 0; i < nPartants; i++) {
				final Participation p = course.getParticipations().get(i);
				cote = p.getCote();
				if (cote == null || cote < minCote || cote > maxCote//
						|| p.getCoursesTotal() == null || p.getCoursesTotal().intValue() < minCourse//
				)
					continue;
				final double probaImplicite = 1.0 / cote;
				final double probaModele = probasValue[i];
				if (probaModele > seuil * probaImplicite) { // valeur
															// seuil=1.3
					// Pari value !
					totalMise1 += 1.0;
					nbParis1++;
					final Integer place = course.getParticipations().get(i).getPlace();
					if (place != null && place == 1)
						totalRetour1 += cote;
				}
			}
			//
			//
			final List<Integer> ordre = new ArrayList<>();
			for (int i = 0; i < nPartants; i++)
				ordre.add(i);
			ordre.sort((a, b) -> Double.compare(probas[b], probas[a]));
			if (ordre.get(0) == winnerIdx)
				top1Hits++;
			if (ordre.subList(0, Math.min(3, nPartants)).contains(winnerIdx))
				top3Hits++;
			if (ordre.subList(0, Math.min(5, nPartants)).contains(winnerIdx))
				top5Hits++;
		}
		final double roi = (totalRetour - totalMise) / totalMise;
		System.out.println("Paris : " + nbParis);
		System.out.println("Gagnants : " + nbGagnants + " (" + 100.0 * nbGagnants / nbParis + "%)");
		System.out.println("ROI : " + roi * 100 + " %");
		final double roi1 = (totalRetour1 - totalMise1) / totalMise1;
		System.out.println("Paris : " + nbParis1);
		// System.out.println("Gagnants : " + nbGagnants + " (" + 100.0 *
		// nbGagnants / nbParis + "%)");
		System.out.println("Pari value : " + roi1 * 100 + " %  seuil=" + seuil + " ,température=" + temp + " ,"
				+ minCote + " < cote < " + maxCote + " , minCourses=" + minCourse);
		System.out.println("Top-1=" + (double) top1Hits / coursesValid.size() + //
				"  Top-3=" + (double) top3Hits / coursesValid.size() + //
				"  Top-5=" + (double) top5Hits / coursesValid.size());
		//
		//
		//
		// Tester plusieurs températures
		final double[] temperatures = { 0.5, 0.6, 0.7, 0.8, 0.9, 1.0, 1.1, 1.2, 1.3, 1.5, 1.8, 2.0 };
		double meilleurLogLoss = Double.MAX_VALUE;
		double meilleurT = 1.0;
		if (false)
			for (final double T : temperatures) {
				double logLoss = 0;
				for (final Course course : coursesValid) {
					final int n = course.getParticipations().size();
					int winnerIdx = -1;
					for (int i = 0; i < n; i++)
						if (course.getParticipations().get(i).getPlace() != null
								&& course.getParticipations().get(i).getPlace() == 1) {
							winnerIdx = i;
							break;
						}
					if (winnerIdx < 0)
						continue;
					// Prédiction
					final MatrixData md = new DatasetBuilder(course).getMatrixData();
					final double[] scores = booster.predictForMat(md.matrix, n, DatasetBuilder.getnFeatures(), true,
							PredictionType.C_API_PREDICT_NORMAL);
					// Softmax avec température T
					double maxScore = Double.NEGATIVE_INFINITY;
					for (final double s : scores)
						if (s > maxScore)
							maxScore = s;
					final double[] probas = new double[n];
					double sum = 0;
					for (int i = 0; i < n; i++) {
						probas[i] = Math.exp((scores[i] - maxScore) / T);
						sum += probas[i];
					}
					for (int i = 0; i < n; i++)
						probas[i] /= sum;
					// Trouver le gagnant
					// Log-Loss
					logLoss += -Math.log(Math.max(probas[winnerIdx], 1e-12));
				}
				final double avgLogLoss = logLoss / coursesValid.size();
				System.out.println("T=" + T + " → Log-Loss=" + avgLogLoss);
				if (avgLogLoss < meilleurLogLoss) {
					meilleurLogLoss = avgLogLoss;
					meilleurT = T;
				}
			}
		// System.out.println("Meilleure température : " + meilleurT);
		//
		//
		// Tester plusieurs températures
		// final double[] temperatures = { 0.8, 0.9, 1.0, 1.1, 1.2, 1.3,
		// 1.5, 1.8, 2.0 };
		final double[] logLoss = new double[temperatures.length];
		for (final Course course : coursesValid) {
			final int n = course.getParticipations().size();
			int winnerIdx = -1;
			for (int i = 0; i < n; i++)
				if (course.getParticipations().get(i).getPlace() != null
						&& course.getParticipations().get(i).getPlace() == 1) {
					winnerIdx = i;
					break;
				}
			if (winnerIdx < 0)
				continue;
			// Prédiction
			final MatrixData md = new DatasetBuilder(course).getMatrixData();
			final double[] scores = booster.predictForMat(md.matrix, n, DatasetBuilder.getnFeatures(), true,
					PredictionType.C_API_PREDICT_NORMAL);
			double maxScore = Double.NEGATIVE_INFINITY;
			for (final double s : scores)
				if (s > maxScore)
					maxScore = s;
			for (int t = 0; t < temperatures.length; t++) {
				// Softmax avec température T
				final double[][] probas = new double[temperatures.length][n];
				final double[] sum = new double[temperatures.length];
				for (int i = 0; i < n; i++) {
					probas[t][i] = Math.exp((scores[i] - maxScore) / temperatures[t]);
					sum[t] += probas[t][i];
				}
				for (int i = 0; i < n; i++)
					probas[t][i] /= sum[t];
				// Trouver le gagnant
				// Log-Loss
				logLoss[t] += -Math.log(Math.max(probas[t][winnerIdx], 1e-12));
			}
		}
		for (int t = 0; t < temperatures.length; t++) {
			final double avgLogLoss = logLoss[t] / coursesValid.size();
			System.out.println("T=" + temperatures[t] + " → Log-Loss=" + avgLogLoss);
			if (avgLogLoss < meilleurLogLoss) {
				meilleurLogLoss = avgLogLoss;
				meilleurT = temperatures[t];
			}
		}
		System.out.println("Meilleure température : " + meilleurT);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 déc. 2026 15:51:38
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param coursesValid
	 * @throws ApplicationException
	 * @throws IOException
	 * @throws LGBMException
	 */
	private void validationQwen(final CollectionSet<Course> coursesValid)
			throws ApplicationException, IOException, LGBMException {
		try {
			// 1. Initialisation des compteurs AVANT la boucle
			final int[] trancheCounts = new int[4]; // Pour <2, 2-5, 5-10, >10
			final int[] trancheGagnants = new int[4];
			final double[] trancheMises = new double[4];
			final double[] trancheGains = new double[4];
			int totalParisSimules = 0;
			double totalGainsSimules = 0.0;
			int count = 0;
			for (final Course course : coursesValid) {
				count++;
				if (count % 1000 == 0)
					printProgress(count, coursesValid.size(), 30);
				final MatrixData md = new DatasetBuilder(course).getMatrixData();
				final int nPartants = course.getParticipations().size();
				final double[] scores = booster.predictForMat(md.matrix, nPartants, DatasetBuilder.getnFeatures(), true,
						PredictionType.C_API_PREDICT_NORMAL);
				// on utilise la méilleure température clculée précédemment
				final double[] probasValue = softmaxAvecTemperature(scores, 0.8);
				// -------------------------
				// 2. Trouver l'indice du cheval que le modèle prédit N°1 (max
				// de
				// proba)
				int predictedWinnerIdx = 0;
				double maxProb = -1.0;
				for (int i = 0; i < nPartants; i++)
					if (probasValue[i] > maxProb) {
						maxProb = probasValue[i];
						predictedWinnerIdx = i;
					}
				// 3. Récupérer l'objet Participation du cheval prédit N°1
				final Participation participation = course.getParticipations().get(predictedWinnerIdx);
				// ⚠️ ADAPTE ICI le nom de la méthode pour obtenir la cote (ex:
				// getRapport(), getCote(), getRapportSimpleGagnant())
				final double cote = participation.getCote() != null ? participation.getCote() : 5.0f;
				// 4. Vérifier si ce cheval a réellement gagné la course
				final boolean aGagne = participation.getPlace() != null && participation.getPlace() == 1;
				// 5. Déterminer la tranche de cote de notre prédiction
				final int tranche = cote < 2.0 ? 0 : cote < 5.0 ? 1 : cote < 10.0 ? 2 : 3;
				// 6. Mettre à jour les statistiques (on simule 1€ de mise sur
				// le
				// favori du modèle)
				trancheCounts[tranche]++;
				totalParisSimules++;
				trancheMises[tranche] += 1.0; // 1€ dе miѕе
				if (aGagne) {
					trancheGagnants[tranche]++;
					trancheGains[tranche] += cote;
					totalGainsSimules += cote; // On récupère la mise (1€) * la
												// cote
				}
			}
			// 7. Affichage des résultats APRÈS la boucle
			System.out.println("\n========================================");
			System.out.println(" ANALYSE BIAIS FAVORI-OUTSIDER (Top-1)");
			System.out.println("========================================");
			final String[] labels = { "< 2.0", "2.0 - 4.9", "5.0 - 9.9", ">= 10.0" };
			int totalGagnantsTrouves = 0;
			for (int i = 0; i < 4; i++) {
				final int paris = trancheCounts[i];
				final int gagnants = trancheGagnants[i];
				totalGagnantsTrouves += gagnants;
				final double roi = trancheMises[i] > 0 ? (trancheGains[i] - trancheMises[i]) * 100.0 / trancheMises[i]
						: 0;
				final double tauxReussite = paris > 0 ? gagnants * 100.0 / paris : 0.0;
				System.out.printf(
						"Cotes %-9s : %5d paris | %5d gagnants | Taux de réussite : %5.1f | Mise=%.0f€ | Gains=%.2f€ | ROI=%.2f%%%n",
						labels[i], paris, gagnants, tauxReussite, trancheMises[i], trancheGains[i], roi);
			}
			System.out.println("----------------------------------------");
			final double roiGlobal = totalParisSimules > 0
					? (totalGainsSimules - totalParisSimules) * 100.0 / totalParisSimules
					: 0.0;
			System.out.printf("TOTAL : %d paris simulés, %d gagnants trouvés.%n", totalParisSimules,
					totalGagnantsTrouves);
			System.out.printf("ROI GLOBAL SIMULÉ (sur le Top-1 du modèle) : %.2f%%%n", roiGlobal);
			System.out.println("========================================\n");
		} catch (final Exception e) {
			throw e;
		}
	}
}