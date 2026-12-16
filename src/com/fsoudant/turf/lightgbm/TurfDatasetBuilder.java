package com.fsoudant.turf.lightgbm;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fsoudant.turf.Course;
import com.fsoudant.turf.Participation;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.Tools;

import io.github.metarank.lightgbm4j.LGBMDataset;
import io.github.metarank.lightgbm4j.LGBMException;

public class TurfDatasetBuilder {
	private static final int Ca0_ELO_CHEVAL = 0;
	private static final int Ca1_NB_COURSES_TOTAL = Ca0_ELO_CHEVAL + 1;
	private static final int Ca2_NB_COURSES_12M = Ca1_NB_COURSES_TOTAL + 1;
	private static final int Ca3_NB_JOURS_DERNIERE = Ca2_NB_COURSES_12M + 1;
	private static final int Ca4_FORM3 = Ca3_NB_JOURS_DERNIERE + 1;
	private static final int Ca5_FORM5 = Ca4_FORM3 + 1;
	private static final int Ca6_VICTOIRE10 = Ca5_FORM5 + 1;
	private static final int Ca7_TAUX_DISQU = Ca6_VICTOIRE10 + 1;
	private static final int Ca8_TAUX_NC = Ca7_TAUX_DISQU + 1;
	private static final int Cb1_ELO_JOCKEY = Ca8_TAUX_NC + 1;
	private static final int Cb2_ELO_ENTRAINEUR = Cb1_ELO_JOCKEY + 1;
	private static final int Cb3_LOG_GAINS_CHEVAL = Cb2_ELO_ENTRAINEUR + 1;
	private static final int Cb4_LOG_GAINS_JOCKEY = Cb3_LOG_GAINS_CHEVAL + 1;
	private static final int Cb5_LOG_GAINS_ENTRAINEUR = Cb4_LOG_GAINS_JOCKEY + 1;
	private static final int Cb6_AGE = Cb5_LOG_GAINS_ENTRAINEUR + 1;
	// private static final int Cb7_AGE_OK = Cb6_AGE+1;
	private static final int Cb8_SEXE = Cb6_AGE + 1;
	private static final int Cb9_TYPE_FER = Cb8_SEXE + 1;
	// private static final int Cc0_TYPE_FER_OK = 10;
	private static final int Cc1_CORDE = Cb9_TYPE_FER + 1;
	// private static final int Cc2_CORDE_OK = 12;
	private static final int Cc3_POIDS = Cc1_CORDE + 1;
	// private static final int Cc4_POIDS_OK = 14;
	private static final int Cc5_HANDICAP_DIST = Cc3_POIDS + 1;
	// private static final int Cc6_HANDICAP_DIST_OK = 16;
	private static final int Cc7_RATIO_HANDICAP = Cc5_HANDICAP_DIST + 1;
	// private static final int Cc8_RATIO_HANDICAP_OK = 18;
	private static final int Cc9_TYPE_COURSE = Cc7_RATIO_HANDICAP + 1;
	private static final int Cd0_DISTANCE_COURSE = Cc9_TYPE_COURSE + 1;
	private static final int Cd1_DOTATION = Cd0_DISTANCE_COURSE + 1;
	private static final int Cd2_AGE_MIN = Cd1_DOTATION + 1;
	private static final int Cd3_AGE_MAX = Cd2_AGE_MIN + 1;
	private static final int Cd4_NB_PARTANTS = Cd3_AGE_MAX + 1;
	private static final int Cd5_RANG_ELO = Cd4_NB_PARTANTS + 1;
	private static final int N_FEATURES = Cd5_RANG_ELO + 1;

	// ============================================================
	// Construire le Dataset d'entraînement (utilise buildMatrix)
	// ============================================================
	public static LGBMDataset buildDataset(final java.sql.Date deb, final java.sql.Date fin,
			final LGBMDataset reference) throws LGBMException, IOException, ApplicationException {
		final MatrixData md = buildMatrix(deb, fin);
		final LGBMDataset ds = LGBMDataset.createFromMat(md.matrix, md.nRows, N_FEATURES, true, "", reference);
		ds.setField("label", md.labels);
		ds.setField("weight", md.weights);
		ds.setField("group", md.group);
		return ds;
	}

	// ============================================================
	// Construire le Dataset d'entraînement (utilise buildMatrix)
	// ============================================================
	public static LGBMDataset buildDataset(final List<Course> courses, final LGBMDataset reference)
			throws LGBMException, IOException, ApplicationException {
		final MatrixData md = buildMatrix(courses);
		final LGBMDataset ds = LGBMDataset.createFromMat(md.matrix, md.nRows, N_FEATURES, true, "", reference);
		ds.setField("label", md.labels);
		ds.setField("weight", md.weights);
		ds.setField("group", md.group);
		return ds;
	}

	/**
	 * Transforme une liste de Course en LGBMDataset prêt pour LightGBM4j.
	 * Prérequis : les courses sont triées par date croissante.
	 *
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static MatrixData buildMatrix(java.sql.Date deb, final java.sql.Date fin)
			throws LGBMException, IOException, ApplicationException {
		// 1) Compter les lignes (= total de partants réels ; les non partants
		// ne figurent pas dans course.getParticipations())
		final int totalRows = Participation.getNbParticipations(deb, fin, true);
		// 2) Allouer matrice, labels, weights, group
		final float[] matrix = new float[totalRows * N_FEATURES];
		final float[] labels = new float[totalRows];
		final float[] weights = new float[totalRows];
		final int[] group = new int[Course.getNbCourses(deb, fin, true)];
		int row = 0;
		int courseIdx = 0;
		// 3) Remplir course par course
		for (; deb.getTime() <= fin.getTime(); deb = new java.sql.Date(deb.getTime() + Tools.JOUR)) {
			for (final Course course : Course.getCourses(deb, deb, true)) {
				final List<Participation> partants = course.getParticipations();
				final int n = partants.size();
				try {
					group[courseIdx++] = n;
				} catch (final Exception e) {
					e.printStackTrace();
				}
				// --- Rang Elo dans la course (1 = meilleur) ---
				// Calculé sur TOUS les partants, y compris ceux qui seront
				// non classés : au moment de la prédiction, on ne le sait pas.
				final List<Participation> parElo = new ArrayList<>(partants);
				parElo.sort((a, b) -> {
					try {
						return Integer.compare(b.getEloPrecedentCheval(), a.getEloPrecedentCheval());
					} catch (ApplicationException | IOException e) {
						e.printStackTrace();
					}
					return 0;
				});
				final Map<Participation, Integer> rangEloMap = new HashMap<>();
				for (int i = 0; i < parElo.size(); i++)
					rangEloMap.put(parElo.get(i), i + 1);
				// --- Distance standard de la course ---
				final Integer distanceCourse = course.getDistance();
				// --- Une ligne par partant ---
				for (final Participation p : partants) {
					int col = 0;
					// ----- Features individuelles (toutes connues avant la
					// course)
					// -----
					matrix[row * N_FEATURES + col++] = p.getEloPrecedentCheval();
					matrix[row * N_FEATURES + col++] = p.getCoursesTotal().intValue() >= 0
							? p.getCoursesTotal().intValue()
							: Float.NaN;
					matrix[row * N_FEATURES + col++] = p.getCourses_12().intValue() >= 0 ? p.getCourses_12()
							: Float.NaN;
					matrix[row * N_FEATURES + col++] = p.getJoursDepuisDerniere().intValue() >= 0
							? p.getJoursDepuisDerniere()
							: Float.NaN;
					matrix[row * N_FEATURES + col++] = p.getForm_3();
					matrix[row * N_FEATURES + col++] = p.getForm_5();
					matrix[row * N_FEATURES + col++] = p.getVictoire_10().intValue() >= 0 ? p.getVictoire_10()
							: Float.NaN;
					matrix[row * N_FEATURES + col++] = p.getTauxDisqua();
					matrix[row * N_FEATURES + col++] = p.getTauxNC();
					matrix[row * N_FEATURES + col++] = p.getEloPrecedentJockey();
					matrix[row * N_FEATURES + col++] = p.getEloPrecedentEntraineur();
					matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentCheval());
					matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentJockey());
					matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentEntraineur());
					// ----- Age (nullable) -----
					if (p.getAge() != null && p.getAge().getAgeAsFloat() != null)
						matrix[row * N_FEATURES + col++] = p.getAge().getAgeAsFloat();
					// matrix[row * N_FEATURES + col++] = 1f;
					else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					matrix[row * N_FEATURES + col++] = p.getCheval().getType() != null
							? p.getCheval().getType().getUID()
							: Float.NaN;
					// -------Type de fer (nullable) ----------
					if (p.getTypeFer() != null)
						matrix[row * N_FEATURES + col++] = p.getTypeFer().getUID();
					// matrix[row * N_FEATURES + col++] = 1f;
					else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					// ----- Corde (nullable) -----
					if (p.getCorde() != null) {
						matrix[row * N_FEATURES + col++] = p.getCorde();
						matrix[row * N_FEATURES + col++] = 1f;
					} else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					// ----- Poids handicap (nullable) -----
					if (p.getPoids() != null)
						matrix[row * N_FEATURES + col++] = p.getPoids();
					// matrix[row * N_FEATURES + col++] = 1f;
					else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					// ----- Handicap distance (nullable) -----
					// participation.getDistance() = longueur totale à parcourir
					// course.getDistance() = longueur standard de la course
					// handicap = total - standard (positif = recul, négatif =
					// avance)
					final Integer distPart = p.getDistance();
					final boolean distOk = distPart != null && distanceCourse != null;
					if (distOk)
						matrix[row * N_FEATURES + col++] = distPart - distanceCourse;
					// matrix[row * N_FEATURES + col++] = 1f;
					else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					// ----- Ratio handicap / distance course (nullable) -----
					if (distOk && distanceCourse > 0) {
						final float ratio = (float) ((distPart - distanceCourse) / (double) distanceCourse);
						matrix[row * N_FEATURES + col++] = ratio;
						// matrix[row * N_FEATURES + col++] = 1f;
					} else
						matrix[row * N_FEATURES + col++] = Float.NaN;
					// matrix[row * N_FEATURES + col++] = 0f;
					// ----- Contexte de la course -----
					matrix[row * N_FEATURES + col++] = course.getTypeCourse().getUID();
					matrix[row * N_FEATURES + col++] = distanceCourse != null ? distanceCourse : Float.NaN;
					matrix[row * N_FEATURES + col++] = course.getDotation() != null ? course.getDotation() : Float.NaN;
					matrix[row * N_FEATURES + col++] = course.getAgeMin() != null ? course.getAgeMin() : Float.NaN;
					matrix[row * N_FEATURES + col++] = course.getAgeMax() != null ? course.getAgeMax() : Float.NaN;
					matrix[row * N_FEATURES + col++] = n; // nb_partants
					matrix[row * N_FEATURES + col] = rangEloMap.get(p); // rang_elo
					// ----- Label et weight -----
					if (p.getPlace() != null && p.getPlace().intValue() >= 1) {
						final int place = p.getPlace().intValue();
						// Cheval classé : label selon la place
						// 7e et au-delà :neutre
						labels[row] = place > 6 ? 0 : 7 - place;
						weights[row] = 1.0f;
					} else {
						// disqualifié : exclu de la perte
						labels[row] = 0;
						weights[row] = 0.0f;
					}
					assert col == N_FEATURES : "Décalage colonne : " + col;
					row++;
				}
			}
			System.gc();
		}
		return new MatrixData(matrix, labels, weights, group, totalRows);
	}

	/**
	 * Transforme une liste de Course en LGBMDataset prêt pour LightGBM4j.
	 * Prérequis : les courses sont triées par date croissante.
	 *
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static MatrixData buildMatrix(final List<Course> courses)
			throws LGBMException, IOException, ApplicationException {
		// 1) Compter les lignes (= total de partants réels ; les non partants
		// ne figurent pas dans course.getParticipations())
		int totalRows = 0;
		int totalCourses = 0;
		for (final Course c : courses)
			if (c.isCourue()) {
				totalCourses++;
				totalRows += c.getParticipations().size();
			}
		// 2) Allouer matrice, labels, weights, group
		final float[] matrix = new float[totalRows * N_FEATURES];
		final float[] labels = new float[totalRows];
		final float[] weights = new float[totalRows];
		final int[] group = new int[totalCourses];
		int row = 0;
		int courseIdx = 0;
		// 3) Remplir course par course
		for (final Course course : courses) {
			if (!course.isCourue())
				continue;
			final List<Participation> partants = course.getParticipations();
			final int n = partants.size();
			group[courseIdx++] = n;
			// --- Rang Elo dans la course (1 = meilleur) ---
			// Calculé sur TOUS les partants, y compris ceux qui seront
			// non classés : au moment de la prédiction, on ne le sait pas.
			final List<Participation> parElo = new ArrayList<>(partants);
			parElo.sort((a, b) -> {
				try {
					return Integer.compare(b.getEloPrecedentCheval(), a.getEloPrecedentCheval());
				} catch (ApplicationException | IOException e) {
					e.printStackTrace();
				}
				return 0;
			});
			final Map<Participation, Integer> rangEloMap = new HashMap<>();
			for (int i = 0; i < parElo.size(); i++)
				rangEloMap.put(parElo.get(i), i + 1);
			// --- Distance standard de la course ---
			final Integer distanceCourse = course.getDistance();
			// --- Une ligne par partant ---
			for (final Participation p : partants) {
				int col = 0;
				// ----- Features individuelles (toutes connues avant la course)
				// -----
				matrix[row * N_FEATURES + col++] = p.getEloPrecedentCheval();
				matrix[row * N_FEATURES + col++] = p.getCoursesTotal().intValue() >= 0 ? p.getCoursesTotal().intValue()
						: Float.NaN;
				matrix[row * N_FEATURES + col++] = p.getCourses_12().intValue() >= 0 ? p.getCourses_12() : Float.NaN;
				matrix[row * N_FEATURES + col++] = p.getJoursDepuisDerniere().intValue() >= 0
						? p.getJoursDepuisDerniere()
						: Float.NaN;
				matrix[row * N_FEATURES + col++] = p.getForm_3();
				matrix[row * N_FEATURES + col++] = p.getForm_5();
				matrix[row * N_FEATURES + col++] = p.getVictoire_10().intValue() >= 0 ? p.getVictoire_10() : Float.NaN;
				matrix[row * N_FEATURES + col++] = p.getTauxDisqua();
				matrix[row * N_FEATURES + col++] = p.getTauxNC();
				matrix[row * N_FEATURES + col++] = p.getEloPrecedentJockey();
				matrix[row * N_FEATURES + col++] = p.getEloPrecedentEntraineur();
				matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentCheval());
				matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentJockey());
				matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentEntraineur());
				// ----- Age (nullable) -----
				if (p.getAge() != null && p.getAge().getAgeAsFloat() != null)
					matrix[row * N_FEATURES + col++] = p.getAge().getAgeAsFloat();
				// matrix[row * N_FEATURES + col++] = 1f;
				else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				matrix[row * N_FEATURES + col++] = p.getCheval().getType() == null ? Float.NaN
						: p.getCheval().getType().getUID();
				// -------Type de fer (nullable) ----------
				if (p.getTypeFer() != null)
					matrix[row * N_FEATURES + col++] = p.getTypeFer().getUID();
				// matrix[row * N_FEATURES + col++] = 1f;
				else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				// ----- Corde (nullable) -----
				if (p.getCorde() != null)
					matrix[row * N_FEATURES + col++] = p.getCorde();
				// matrix[row * N_FEATURES + col++] = 1f;
				else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				// ----- Poids handicap (nullable) -----
				if (p.getPoids() != null)
					matrix[row * N_FEATURES + col++] = p.getPoids();
				// matrix[row * N_FEATURES + col++] = 1f;
				else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				// ----- Handicap distance (nullable) -----
				// participation.getDistance() = longueur totale à parcourir
				// course.getDistance() = longueur standard de la course
				// handicap = total - standard (positif = recul, négatif =
				// avance)
				final Integer distPart = p.getDistance();
				final boolean distOk = distPart != null && distanceCourse != null;
				if (distOk)
					matrix[row * N_FEATURES + col++] = distPart - distanceCourse;
				// matrix[row * N_FEATURES + col++] = 1f;
				else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				// ----- Ratio handicap / distance course (nullable) -----
				if (distOk && distanceCourse > 0) {
					final float ratio = (float) ((distPart - distanceCourse) / (double) distanceCourse);
					matrix[row * N_FEATURES + col++] = ratio;
					// matrix[row * N_FEATURES + col++] = 1f;
				} else
					matrix[row * N_FEATURES + col++] = Float.NaN;
				// matrix[row * N_FEATURES + col++] = 0f;
				// ----- Contexte de la course -----
				matrix[row * N_FEATURES + col++] = course.getTypeCourse().getUID();
				matrix[row * N_FEATURES + col++] = distanceCourse != null ? distanceCourse : Float.NaN;
				matrix[row * N_FEATURES + col++] = course.getDotation();
				matrix[row * N_FEATURES + col++] = course.getAgeMin() != null ? course.getAgeMin() : Float.NaN;
				matrix[row * N_FEATURES + col++] = course.getAgeMax() != null ? course.getAgeMax() : Float.NaN;
				matrix[row * N_FEATURES + col++] = n; // nb_partants
				matrix[row * N_FEATURES + col] = rangEloMap.get(p); // rang_elo
				// ----- Label et weight -----
				if (p.getPlace() != null && p.getPlace().intValue() >= 1) {
					final int place = p.getPlace().intValue();
					// Cheval classé : label selon la place
					// 7e et au-delà :neutre
					// labels[row] = place > 6 ? 0 : 7 - place;
					labels[row] = place > 14 ? 0 : 15 - place;
					weights[row] = 1.0f;
				} else {
					// disqualifié : exclu de la perte
					labels[row] = 0;
					weights[row] = 0.0f;
				}
				assert col == N_FEATURES : "Décalage colonne : " + col;
				row++;
			}
		}
		return new MatrixData(matrix, labels, weights, group, totalRows);
	}

	public static int getnFeatures() {
		return N_FEATURES;
	}
}
