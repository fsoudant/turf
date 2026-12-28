package com.fsoudant.turf.lightgbm;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fsoudant.turf.Course;
import com.fsoudant.turf.Participation;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Tools;

import io.github.metarank.lightgbm4j.LGBMDataset;
import io.github.metarank.lightgbm4j.LGBMException;

public class DatasetBuilder {
	public static final int C00_0_THETA_H = 0;
	public static final int C00_1_SPEC_H = C00_0_THETA_H + 1;
	public static final int C00_2_SIGMA_H = C00_1_SPEC_H + 1;
	public static final int C00_3_VAR_H = C00_2_SIGMA_H + 1;
	public static final int C01_NB_COURSES_TOTAL = C00_3_VAR_H + 1;
	public static final int C02_NB_COURSES_12M = C01_NB_COURSES_TOTAL + 1;
	public static final int C03_NB_JOURS_DERNIERE = C02_NB_COURSES_12M + 1;
	public static final int C04_FORM3 = C03_NB_JOURS_DERNIERE + 1;
	public static final int C05_FORM5 = C04_FORM3 + 1;
	public static final int C06_VICTOIRE10 = C05_FORM5 + 1;
	public static final int C07_TAUX_DISQU = C06_VICTOIRE10 + 1;
	public static final int C08_TAUX_NC = C07_TAUX_DISQU + 1;
	public static final int C09_0_THETA_J = C08_TAUX_NC + 1;
	public static final int C09_1_SPEC_J = C09_0_THETA_J + 1;
	public static final int C10_0_THETA_T = C09_1_SPEC_J + 1;
	public static final int C10_1_SPEC_T = C10_0_THETA_T + 1;
	public static final int C11_LOG_GAINS_CHEVAL = C10_1_SPEC_T + 1;
	public static final int C12_LOG_GAINS_JOCKEY = C11_LOG_GAINS_CHEVAL + 1;
	public static final int C13_LOG_GAINS_ENTRAINEUR = C12_LOG_GAINS_JOCKEY + 1;
	public static final int C14_AGE = C13_LOG_GAINS_ENTRAINEUR + 1;
	public static final int C15_SEXE = C14_AGE + 1;
	public static final int C16_TYPE_FER = C15_SEXE + 1;
	public static final int C17_CORDE = C16_TYPE_FER + 1;
	public static final int C18_POIDS = C17_CORDE + 1;
	public static final int C19_HANDICAP_DIST = C18_POIDS + 1;
	public static final int C20_RATIO_HANDICAP = C19_HANDICAP_DIST + 1;
	public static final int C21_TYPE_COURSE = C20_RATIO_HANDICAP + 1;
	public static final int C22_DISTANCE_COURSE = C21_TYPE_COURSE + 1;
	public static final int C23_DOTATION = C22_DISTANCE_COURSE + 1;
	// public static final int Cd2_AGE_MIN = Cd1_DOTATION + 1;
	// public static final int Cd3_AGE_MAX = Cd2_AGE_MIN + 1;
	// public static final int Cd4_NB_PARTANTS = Cd3_AGE_MAX + 1;
	// public static final int Cd5_RANG_ELO = Cd4_NB_PARTANTS + 1;
	public static final int N_FEATURES = C23_DOTATION + 1;
	private int courseIdx = 0;
	private final int[] group;
	private final float[] labels;
	private final float[] matrix;
	private int row = 0;
	//
	//
	private final int totalRows;
	private final float[] weights;

	public static int getnFeatures() {
		return N_FEATURES;
	}

	public DatasetBuilder(final CollectionSet<Course> courses) throws ApplicationException, IOException {
		super();
		int n = 0;
		for (final Course course : courses)
			n += course.getNbParticipants().intValue();
		totalRows = n;
		labels = new float[totalRows];
		weights = new float[totalRows];
		matrix = new float[totalRows * N_FEATURES];
		group = new int[courses.size()];
		for (final Course course : courses)
			addCourse(course);
	}

	public DatasetBuilder(final Course course) throws ApplicationException, IOException {
		super();
		totalRows = course.getParticipations().size();
		labels = new float[totalRows];
		weights = new float[totalRows];
		matrix = new float[totalRows * N_FEATURES];
		group = new int[1];
		addCourse(course);
	}

	public DatasetBuilder(java.sql.Date deb, final java.sql.Date fin) throws ApplicationException, IOException {
		super();
		totalRows = Participation.getNbParticipations(deb, fin, true);
		weights = new float[totalRows];
		labels = new float[totalRows];
		matrix = new float[totalRows * N_FEATURES];
		group = new int[Course.getNbCourses(deb, fin, true)];
		int n = 0;
		for (; deb.getTime() <= fin.getTime(); deb = new java.sql.Date(deb.getTime() + Tools.JOUR)) {
			for (final Course course : Course.getCourses(deb, deb, true)) {
				addCourse(course);
				n++;
			}
			if (n == 100) {
				System.gc();
				n = 0;
			}
		}
		System.gc();
	}

	public LGBMDataset getDataset(final LGBMDataset reference) throws LGBMException {
		final MatrixData md = getMatrixData();
		final LGBMDataset ds = LGBMDataset.createFromMat(md.matrix, md.nRows, N_FEATURES, true, "", reference);
		ds.setField("label", md.labels);
		ds.setField("weight", md.weights);
		ds.setField("group", md.group);
		return ds;
	}

	public MatrixData getMatrixData() {
		return new MatrixData(matrix, labels, weights, group, totalRows);
	}

	private void addCourse(final Course course) throws IOException, ApplicationException {
		final List<Participation> partants = course.getParticipations();
		final int n = partants.size();
		group[courseIdx++] = n;
		// --- Rang Thurstone dans la course (1 = meilleur) ---
		// Calculé sur TOUS les partants, y compris ceux qui seront
		// non classés : au moment de la prédiction, on ne le sait pas.
		final List<Participation> parTheta = new ArrayList<>(partants);
		parTheta.sort((a, b) -> {
			try {
				return Double.compare(b.getThetaPrecedentH(), a.getThetaPrecedentH());
			} catch (ApplicationException | IOException e) {
				e.printStackTrace();
			}
			return 0;
		});
		final Map<Participation, Integer> rangThetaMap = new HashMap<>();
		for (int i = 0; i < parTheta.size(); i++)
			rangThetaMap.put(parTheta.get(i), i + 1);
		// --- Distance standard de la course ---
		final Integer distanceCourse = course.getDistance();
		// --- Une ligne par partant ---
		for (final Participation p : partants) {
			int col = 0;
			// ----- Features individuelles (toutes connues avant la course)
			// -----
			// ----- Features Thurstone du cheval -----
			final Integer joursH = p.getJoursDepuisDerniere();
			final double gH = Math.pow(Participation.GAMMA_THURSTONE,
					joursH == null || joursH.intValue() < 0 ? 0 : joursH.intValue());
			matrix[row * N_FEATURES + col++] = (float) (Participation.MU_THURSTONE//
					+ (p.getThetaPrecedentH().doubleValue() - Participation.MU_THURSTONE) * gH); // theta_h
			matrix[row * N_FEATURES + col++] = p.getSpecPrecedentH().floatValue(); // spec_h
			matrix[row * N_FEATURES + col++] = p.getSigmaFormeH().floatValue(); // sigma_h
			matrix[row * N_FEATURES + col++] = p.getVarPrecedentH().floatValue(); // var_h
			matrix[row * N_FEATURES + col++] = p.getCoursesTotal().intValue() >= 0 ? p.getCoursesTotal().intValue()
					: Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getCourses_12().intValue() >= 0 ? p.getCourses_12() : Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getJoursDepuisDerniere().intValue() >= 0 ? p.getJoursDepuisDerniere()
					: Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getForm_3();
			matrix[row * N_FEATURES + col++] = p.getForm_5();
			matrix[row * N_FEATURES + col++] = p.getVictoire_10().intValue() >= 0 ? p.getVictoire_10() : Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getTauxDisqua();
			matrix[row * N_FEATURES + col++] = p.getTauxNC();
			final Integer joursJ = p.getJoursDepuisDerniere();
			final double gJ = Math.pow(Participation.GAMMA_THURSTONE,
					joursJ == null || joursJ.intValue() < 0 ? 0 : joursJ.intValue());
			matrix[row * N_FEATURES + col++] = (float) (Participation.MU_THURSTONE//
					+ (p.getThetaPrecedentJ().doubleValue() - Participation.MU_THURSTONE) * gJ); // theta_j
			matrix[row * N_FEATURES + col++] = p.getSpecPrecedentJ().floatValue(); // spec_j
			final Integer joursT = p.getJoursDepuisDerniere();
			final double gT = Math.pow(Participation.GAMMA_THURSTONE,
					joursT == null || joursT.intValue() < 0 ? 0 : joursT.intValue());
			matrix[row * N_FEATURES + col++] = (float) (Participation.MU_THURSTONE//
					+ (p.getThetaPrecedentT().doubleValue() - Participation.MU_THURSTONE) * gT); // theta_t
			matrix[row * N_FEATURES + col++] = p.getSpecPrecedentT().floatValue(); // spec_t
			matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentCheval());
			matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentJockey());
			matrix[row * N_FEATURES + col++] = (float) Math.log1p(p.getGainPrecedentEntraineur());
			matrix[row * N_FEATURES + col++] = p.getAge() != null && p.getAge().getAgeAsFloat() != null
					? p.getAge().getAgeAsFloat()
					: Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getCheval().getType() != null ? p.getCheval().getType().getUID() : -1;
			matrix[row * N_FEATURES + col++] = p.getTypeFer() != null ? p.getTypeFer().getUID() : -1;
			matrix[row * N_FEATURES + col++] = p.getCorde() != null ? p.getCorde() : Float.NaN;
			matrix[row * N_FEATURES + col++] = p.getPoids() != null ? p.getPoids() : Float.NaN;
			// participation.getDistance() = longueur totale à parcourir
			// course.getDistance() = longueur standard de la course
			// handicap = total - standard (positif = recul, négatif = avance)
			final Integer distPart = p.getDistance();
			final boolean distOk = distPart != null && distanceCourse != null;
			matrix[row * N_FEATURES + col++] = distOk ? distPart - distanceCourse : Float.NaN;
			if (distOk && distanceCourse > 0) {
				final float ratio = (float) ((distPart - distanceCourse) / (double) distanceCourse);
				matrix[row * N_FEATURES + col++] = ratio;
			} else
				matrix[row * N_FEATURES + col++] = Float.NaN;
			// ----- Contexte de la course -----
			matrix[row * N_FEATURES + col++] = course.getTypeCourse().getUID();
			matrix[row * N_FEATURES + col++] = distanceCourse != null ? distanceCourse : Float.NaN;
			matrix[row * N_FEATURES + col++] = course.getDotation();
			// matrix[row * N_FEATURES + col++] = course.getAgeMin() != null ?
			// course.getAgeMin() : Float.NaN;
			// matrix[row * N_FEATURES + col++] = course.getAgeMax() != null ?
			// course.getAgeMax() : Float.NaN;
			// matrix[row * N_FEATURES + col++] = n; // nb_partants
			// try {
			// matrix[row * N_FEATURES + col] = rangEloMap.get(p); // rang_elo
			// } catch (final ArrayIndexOutOfBoundsException e) {
			// e.printStackTrace();
			// }
			// ----- Label et weight -----
			if (p.getPlace() != null && p.getPlace().intValue() >= 1) {
				final int place = p.getPlace().intValue();
				// Cheval classé : label selon la place
				// 7e et au-delà :neutre
				// labels[row] = place > 6 ? 0 : 7 - place;
				// labels[row] = place > 14 ? 0 : 15 - place;
				labels[row] = place > 8 ? 0 : 9 - place;
				// weights[row] = 1.0f;
			} else
				// disqualifié : exclu de la perte
				labels[row] = 0;
			// weights[row] = 0.0f;
			// nbJoursDepuisLaCourse = nombre de jours entre la course en
			// question et aujourd'hui (ou la course à prédire)
			// Plus c'est ancien, plus le poids diminue de manière exponentielle
			final float poidsTemporel = (float) Math.exp(-p.getJoursDepuisDerniere().intValue() / 365.0);
			// Plafonné à 0.1 pour ne pas ignorer totalement les vieilles
			// données
			weights[row] = Math.max(0.1f, poidsTemporel);
			assert col == N_FEATURES : "Décalage colonne : " + col;
			row++;
		}
	}
}
