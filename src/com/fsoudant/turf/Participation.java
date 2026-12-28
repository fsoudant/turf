package com.fsoudant.turf;

import java.io.IOException;
import java.util.Arrays;

import com.ipl.commun.Age;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 23 déc. 2021
 */
/**
 * @author francoissoudant
 * Créé le 17 déc. 2026
 */
/**
 * @author francoissoudant Créé le 17 déc. 2026
 */
public class Participation extends ObjetPersistant {
	public static final double GAMMA_THURSTONE = 0.999;
	public static final double MU_THURSTONE = 0.0;
	public static final boolean penteCheval = true;
	public static final boolean penteEntr = true;
	public static final boolean penteJock = true;
	public static final int PLACEMENTS = 5;
	public static final boolean placsCheval = true;
	public static final boolean probaCheval = true;
	public static final boolean probaEntr = true;
	public static final boolean probaJock = true;
	public static final boolean r2Cheval = true;
	public static final boolean r2Entr = true;
	public static final boolean r2Jock = true;
	public static final double VAR_THURSTONE_INIT = 4.0;
	private static final boolean EXP = true;
	private final static int[] GAINS = new int[] { 45, 25, 14, 8, 5, 2, 1 };
	private Cheval cheval;
	private Integer corde;
	private Float cote;
	private Course course;
	private transient Integer courses_12;
	private transient Integer coursesTotal;
	private Integer distance;
	private Integer eloCheval;
	private Integer eloEntraineur;
	private Integer eloJockey;
	private transient Integer eloPrecedentCheval;
	private transient Integer eloPrecedentEntraineur;
	private transient Integer eloPrecedentJockey;
	private Entraineur entraineur;
	private transient Float form_3;
	private transient Float form_5;
	private Integer gainCheval;
	private Integer gainEntraineur;
	private Integer gainJockey;
	private transient Integer gainPrecedentCheval;
	private transient Integer gainPrecedentEntraineur;
	private transient Integer gainPrecedentJockey;
	private Jockey jockey;
	private transient Integer joursDepuisDerniere;
	private Integer nh;
	private transient Integer nhPrecedent;
	private Integer numero;
	private Integer place;
	private transient double[] placesCheval;
	private Float poids;
	private transient Double probabiliteCheval;
	private transient Double probabiliteEntraineur;
	private transient Double probabiliteJockey;
	private Integer redKm;
	private Double residus2H;
	private transient Double residus2PrecedentH;
	private transient double sa = Double.NaN;
	private transient Double sigmaFormeH;
	private Double specH;
	private Double specJ;
	private transient Double specPrecedentH;
	private transient Double specPrecedentJ;
	private transient Double specPrecedentT;
	private Double specT;
	private transient Float tauxDisqua;
	private transient Float tauxNC;
	private Integer temps;
	private Double thetaH;
	private Double thetaJ;
	private transient Double thetaPrecedentH;
	private transient Double thetaPrecedentJ;
	private transient Double thetaPrecedentT;
	private Double thetaT;
	private TypeFer typeFer;
	private Integer val;
	private Double varH;
	private Double varJ;
	private transient Double varPrecedentH;
	private transient Double varPrecedentJ;
	private transient Double varPrecedentT;
	private Double varSpecH;
	private Double varSpecJ;
	private transient Double varSpecPrecedentH;
	private Double varSpecT;
	private Double varT;
	private Integer version;
	private transient Integer victoire_10;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 oct. 2026 07:17:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param du
	 * @param au
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static int getNbParticipations(final java.sql.Date du, final java.sql.Date au, final boolean courueSeul)
			throws ApplicationException, IOException {
		return ((Integer) execute("com.fsoudant.turf",
				"select count(*) from participation join course on (course_dateCourse = dateCourse and course_rc = rc) where dateCourse>=?1 and dateCourse<=?2"
						+ (courueSeul ? " and courue=1" : ""),
				new Long[] { Long.valueOf(du.getTime()), Long.valueOf(au.getTime()) }, -1).get(0).get(0)).intValue();
	}

	public static void main(final String... args) {
		try {
			final java.sql.Date date = Tools.getSqlDate(2009, 3, 28);
			System.out.println(date.getTime());
			System.exit(0);
			Statique.connect();
			final CollectionSet<Key> col = execute("com.fsoudant.turf",
					"select course_hippodrome_uid, course_dateCourse, course_numero, numero\n"
							+ "FROM participation GROUP BY course_hippodrome_uid , course_dateCourse ,course_numero,  numero HAVING COUNT(*) > 1",
					null, -1);
			for (final Key k : col) {
				final CollectionSet<Participation> par = retrieveWhere(Participation.class, //
						"where course_hippodrome_uid=?1 and course_dateCourse=?2 and course_numero=?3 and numero=?4",
						new Object[] { k.get(0), k.get(1), k.get(2), k.get(3) }, -1);
				par.get(0).lock();
				par.get(0).delete();
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 *
	 */
	public Participation() {
		super();
	}

	/**
	 * @param course
	 * @param cheval
	 */
	public Participation(final Course course, final Integer numero) {
		super();
		this.course = course;
		this.numero = numero;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#compareTo(com.ipl.persistanceClient.ObjetPersistant)
	 * @uml.property name="x"
	 */
	@Override
	public int compareTo(final ObjetPersistant o) {
		int r = 0;
		if (Tools.notEquals(this, o)) {
			r = Tools.compareTo(this.course, ((Participation) o).course, false);
			if (r == 0)
				r = Tools.compareTo(this.numero, ((Participation) o).numero, false);
		}
		return r;
	}

	/**
	 * Age du cheval
	 *
	 * @Creation date: 4 avr. 2022 10:22:26
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Age getAge() throws ApplicationException, IOException {
		return getCheval() == null ? null
				: getCheval().getAnnee() == null ? null
						: new Age(Tools.getSqlDate(getCheval().getAnnee().intValue(), 1, 1),
								getCourse().getDateCourse());
	}

	/**
	 * Getter of cheval.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="cheval"
	 * @author: fsoudant
	 * @return Returns the Cheval.
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Cheval getCheval() throws ApplicationException, IOException {
		if (cheval != null && !cheval.isConsistant())
			cheval = cheval.retrieveSelf();
		return cheval;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:22:31
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public double[] getCoeffsPlace() throws ApplicationException, IOException {
		final double[] res = new double[5];
		final StringBuilder s = new StringBuilder("select course_dateCourse, place from participation join course on "
				+ "participation.course_dateCourse =course.dateCourse AND " //
				+ "participation.course_rc = course.rc " //
				+ "where course_dateCourse<?1 " //
				+ "and cheval_uid=?2 " //
				+ "and course.typecourse_uid=?3 " //
				+ "and (course.typeschevaux&?4)>0 " //
				+ "and courue=1 "//
				+ "order by course_dateCourse desc limit 5");
		try {
			final CollectionSet<Key> ks = execute("com.fsoudant.turf", s.toString(), new Object[] { //
					Long.valueOf(getCourse().getDateCourse().getTime()), //
					getCheval().getUID(), //
					getCourse().getTypeCourse().getUID(), //
					getCheval().getType().getUID() }, -1);
			for (int idx = 0; idx < res.length; idx++)
				if (ks.size() > idx && ks.get(idx).get(1) != null && (Integer) ks.get(idx).get(1) < 6)
					res[idx] = 0.2d * (6 - ((Integer) ks.get(idx).get(1)).intValue());
		} catch (final Exception e) {
		}
		return res;
	}

	/**
	 * Position par rapport à la corde
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="corde"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getCorde() {
		return corde;
	}

	/**
	 * Cote du cheval
	 *
	 * @Creation date: 17 déc. 2026 12:14:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	public Float getCote() {
		return cote;
	}

	/**
	 * Getter of course.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="course"
	 * @author: fsoudant
	 * @return Returns the Course.
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Course getCourse() throws ApplicationException, IOException {
		if (course != null && !course.isConsistant())
			course = course.retrieveSelf();
		return course;
	}

	/**
	 * Nbre de courses les 12 derniers mois
	 *
	 * @Creation date: 17 déc. 2026 12:14:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getCourses_12() throws ApplicationException, IOException {
		if (courses_12 == null)
			initStatsCheval(getCheval());
		return courses_12;
	}

	/**
	 * Nbre total de courses
	 *
	 * @Creation date: 17 déc. 2026 12:15:28
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getCoursesTotal() throws ApplicationException, IOException {
		if (coursesTotal == null)
			initStatsCheval(getCheval());
		return coursesTotal;
	}

	/**
	 * Handicap de distance
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="distance"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getDistance() {
		return distance;
	}

	/**
	 * Elo Cheval après l'arrivée
	 *
	 * @Creation date: 3 avr. 2022 16:03:55
	 * @uml.property name="chevalElo"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloCheval() throws IOException, ApplicationException {
		if (eloCheval == null && getCourse().isCourue()) {
			lock();
			eloCheval = Integer.valueOf((int) (getEloPrecedentCheval().intValue() //
					+ getKParticipation() * (getSa() - getProbabiliteCheval().doubleValue())));
		}
		return eloCheval;
	}

	/**
	 * Elo Entraineur après l'arrivée
	 *
	 * @Creation date: 3 avr. 2022 16:03:55
	 * @uml.property name="entraineurElo"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloEntraineur() throws ApplicationException, IOException {
		if (eloEntraineur == null && getEntraineur() != null && getCourse().isCourue()) {
			lock();
			eloEntraineur = Integer.valueOf((int) (getEloPrecedentEntraineur().intValue()//
					+ getKParticipation() * (getSa() - getProbabiliteEntraineur().doubleValue())));
		}
		return eloEntraineur;
	}

	/**
	 * Elo Jockey après l'arrivée
	 *
	 * @Creation date: 3 avr. 2022 16:03:55
	 * @uml.property name="jockeyElo"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloJockey() throws ApplicationException, IOException {
		if (eloJockey == null && getJockey() != null && getCourse().isCourue()) {
			lock();
			eloJockey = Integer.valueOf((int) (getEloPrecedentJockey().intValue()//
					+ getKParticipation() * (getSa() - getProbabiliteJockey().doubleValue())));
		}
		return eloJockey;
	}

	/**
	 * Elo Cheval avant l'arrivée de la course
	 *
	 * @Creation date: 4 avr. 2022 10:22:41
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloPrecedentCheval() throws ApplicationException, IOException {
		if (eloPrecedentCheval == null)
			initStatsCheval(getCheval());
		return eloPrecedentCheval;
	}

	/**
	 * Elo Entraineur avant l'arrivée de la course
	 *
	 * @Creation date: 4 avr. 2022 10:22:46
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloPrecedentEntraineur() throws ApplicationException, IOException {
		if (eloPrecedentEntraineur == null) {
			final Integer[] i = getEloGainPrecedent(getEntraineur());
			eloPrecedentEntraineur = i[0];
			gainPrecedentEntraineur = i[1];
		}
		return eloPrecedentEntraineur;
	}

	/**
	 * Elo Jockey avant l'arrivée de la course
	 *
	 * @Creation date: 4 avr. 2022 10:22:49
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getEloPrecedentJockey() throws ApplicationException, IOException {
		if (eloPrecedentJockey == null) {
			final Integer[] i = getEloGainPrecedent(getJockey());
			eloPrecedentJockey = i[0];
			gainPrecedentJockey = i[1];
		}
		return eloPrecedentJockey;
	}

	/**
	 * Getter of entraineur.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="entraineur"
	 * @author: fsoudant
	 * @return Returns the Entraineur.
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Entraineur getEntraineur() throws ApplicationException, IOException {
		if (entraineur != null && !entraineur.isConsistant())
			entraineur = entraineur.retrieveSelf();
		return entraineur;
	}

	/**
	 * Place moyenne sur les 3 dernières courses
	 *
	 * @Creation date: 17 déc. 2026 11:50:32
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Float getForm_3() throws ApplicationException, IOException {
		if (form_3 == null)
			initStatsCheval(getCheval());
		return form_3;
	}

	/**
	 * Place moyenne sur les 3 dernières courses
	 *
	 * @Creation date: 17 déc. 2026 11:50:49
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Float getForm_5() throws ApplicationException, IOException {
		if (form_5 == null)
			initStatsCheval(getCheval());
		return form_5;
	}

	/**
	 * total de gains du cheval y compris ceux de cette course
	 *
	 * @Creation date: 17 déc. 2026 12:02:26
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Integer getGainCheval() throws IOException, ApplicationException {
		if (gainCheval == null) {
			lock();
			gainCheval = Integer.valueOf(getGainPrecedentCheval().intValue());
			if (getCourse().isCourue())
				gainCheval += (int) (getGain() * 75 / 100);
		}
		return gainCheval;
	}

	/**
	 * total de gains de l'entraineur y compris ceux de cette course
	 *
	 * @Creation date: 17 déc. 2026 12:04:10
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getGainEntraineur() throws ApplicationException, IOException {
		if (gainEntraineur == null) {
			lock();
			gainEntraineur = Integer.valueOf(getGainPrecedentEntraineur().intValue());
			if (getCourse().isCourue())
				gainEntraineur += (int) (getGain() * 14 / 100); //
		}
		return gainEntraineur;
	}

	/**
	 * total de gains du jockey y compris ceux de cette course
	 *
	 * @Creation date: 17 déc. 2026 12:04:32
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getGainJockey() throws ApplicationException, IOException {
		if (gainJockey == null) {
			lock();
			gainJockey = Integer.valueOf(getGainPrecedentJockey().intValue());
			if (getCourse().isCourue())
				gainJockey += (int) (getGain() * 8.5 / 100);
		}
		return gainJockey;
	}

	/**
	 * total de gains du cheval avant cette course
	 *
	 * @Creation date: 17 déc. 2026 12:04:48
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getGainPrecedentCheval() throws ApplicationException, IOException {
		if (gainPrecedentCheval == null)
			initStatsCheval(getCheval());
		return gainPrecedentCheval;
	}

	/**
	 * total de gains de l'entraineur avant cette course
	 *
	 * @Creation date: 17 déc. 2026 12:05:26
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getGainPrecedentEntraineur() throws ApplicationException, IOException {
		if (gainPrecedentEntraineur == null) {
			final Integer[] i = getEloGainPrecedent(getEntraineur());
			eloPrecedentEntraineur = i[0];
			gainPrecedentEntraineur = i[1];
		}
		return gainPrecedentEntraineur;
	}

	/**
	 * total de gains du jockey avant cette course
	 *
	 * @Creation date: 17 déc. 2026 12:05:51
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getGainPrecedentJockey() throws ApplicationException, IOException {
		if (gainPrecedentJockey == null) {
			final Integer[] i = getEloGainPrecedent(getJockey());
			eloPrecedentJockey = i[0];
			gainPrecedentJockey = i[1];
		}
		return gainPrecedentJockey;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 12 mars 2022 11:08:39
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param course
	 * @param in
	 * @param out
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	@SuppressWarnings("unused")
	public double[] getInput(final double poidsMax, final double ecartPoids, final double distanceMax,
			final double ecartDistance, final int cordeMax) throws IOException, ApplicationException {
		int c = this.getPlacesCheval().length;
		if (c > 7)
			c = 7;
		final double[] in = new double[40];
		int ix = 0;
		// pour chaque participation (Cheval+Entraineur+Jockey) d'une course
		if (getCourse().hasPoids())
			// impact du poids
			in[ix++] = poidsMax == 0d || ecartPoids == 0d || getPoids() == null ? 0.5
					: (poidsMax - getPoids().doubleValue()) / ecartPoids;
		if (getCourse().hasDistance())
			// impact de la distance
			in[ix++] = distanceMax == 0d || ecartDistance == 0d || getDistance() == null ? 0.5
					: 0.5 + (distanceMax - getDistance().doubleValue()) / ecartDistance;
		if (getCourse().hasCorde())
			// impact de la position au départ
			in[ix++] = getCorde() == null ? 0.5d : (1.0d + cordeMax - getCorde().doubleValue()) / cordeMax;
		//
		if (Participation.probaCheval && c > 0)
			in[ix++] = getProbabiliteCheval();
		if ((Participation.penteCheval || Participation.r2Cheval) && c > 1) {
			final double[] v = getPenteElo(getCheval());
			if (Participation.penteCheval)
				in[ix++] = v[0];
			if (Participation.r2Cheval)
				in[ix++] = v[1];
		}
		if (Participation.placsCheval)
			for (int i = 0; i < c; i++)
				in[ix++] = getPlacesCheval()[i];
		//
		if (Participation.probaEntr)
			in[ix++] = getProbabiliteEntraineur();
		if (Participation.penteEntr || Participation.r2Entr) {
			final double[] v = getPenteElo(getEntraineur());
			if (Participation.penteEntr)
				in[ix++] = v[0];
			if (Participation.r2Entr)
				in[ix++] = v[1];
		}
		//
		if (Participation.probaJock)
			in[ix++] = getProbabiliteJockey();
		if (Participation.penteJock || Participation.r2Jock) {
			final double[] v = getPenteElo(getJockey());
			if (Participation.penteJock)
				in[ix++] = v[0];
			if (Participation.r2Jock)
				in[ix++] = v[1];
		}
		return Arrays.copyOf(in, ix);
	}

	/**
	 * Getter of jockey.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="jockey"
	 * @author: fsoudant
	 * @return Returns the Jockey.
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Jockey getJockey() throws ApplicationException, IOException {
		if (jockey != null && !jockey.isConsistant())
			jockey = jockey.retrieveSelf();
		return jockey;
	}

	/**
	 * nbre de jours depuis la dernière course
	 *
	 * @Creation date: 17 déc. 2026 12:06:13
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	public Integer getJoursDepuisDerniere() {
		return joursDepuisDerniere;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 3 oct. 2026 00:09:51
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public double getKParticipation() throws ApplicationException, IOException {
		return getPlace() == null ? 0.0
				: getPlace().intValue() > 99 ? getCourse().getKBase() * 0.5//
						: getCourse().getKBase();
	}

	/**
	 * numero du cheval.
	 *
	 * @Creation date: 18 janv. 2022 09:50:16
	 * @uml.property name="numero"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getNumero() {
		return numero;
	}

	/**
	 * nbre de participation du participant (Cheval, Entraineur ou Jokey)
	 *
	 * @Creation date: 4 avr. 2022 10:22:57
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public long getParticipations(final Participant participant) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder("select count (*) from participation join course on "//
				+ "participation.course_dateCourse =course.dateCourse AND "//
				+ "participation.course_rc = course.rc "//
				+ "where ?1_uid=?2 "//
				+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4)) "//
				+ "and course.typecourse_uid=?5 "//
				+ "and courue=1 "//
				+ "and (course.typeschevaux&?6)>0;");
		return participant == null ? 0
				: ((Integer) execute("com.fsoudant.turf", s.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse().getUID(), // 5
						getCheval().getType().getUID() // 6
				}, -1).get(0).get(0)).longValue();
	}

	public double[] getPenteElo(final Participant participant) throws ApplicationException, IOException {
		final StringBuilder sb = new StringBuilder(//
				"select participation.course_dateCourse, participation.elo?1 from participation join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and elo?1 is not null "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4)) " //
						+ "and course.typecourse_uid=?5 "//
						+ "and courue=1 "//
						+ "order by course_dateCourse desc , course_numero desc limit 20;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", sb.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID() // 5
				}, -1);
		final double[] res = new double[] { 0.5, 1.0 };
		if (ks.size() == 0)
			return res;
		// transforme les dates en jours écoulés depuis la derniere course
		final long deb = ((Long) ks.get(ks.size() - 1).get(0)).longValue();
		for (int ix = 0; ix < ks.size(); ix++) {
			final Key k = ks.get(ix);
			k.set(0, ((Long) k.get(0) - deb) / Tools.JOUR);
			if (ix == 0) {
				if ((Long) k.get(0) > 730)
					// il y a plus de deux ans
					// suppression de la course
					ks.remove(ix--);
				else {
					// il y a moins de deux ans
					// insert d'une couse fictive avec le même résultat
					ks.insertElementAt(new Key(Long.valueOf(730), k.get(1)), 0);
					ix++;
				}
			} else if (((Long) ks.get(ix - 1).get(0)).longValue() == ((Long) k.get(0)).longValue())
				// déja une course à la même date
				ks.remove(ix-- - 1);
		}
		final int n = ks.size();
		// première passe :calcul des moyennes
		double sumx = 0.0, sumy = 0.0;
		for (int i = n - 1; i > -1; i--) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final int y = ((Integer) ks.get(i).get(1)).intValue();
			sumx += x;
			sumy += y;
		}
		final double xbar = sumx / n;
		final double ybar = sumy / n;
		// second pass: compute summary statistics
		double xxbar = 0.0, xybar = 0.0;
		for (int i = n - 1; i > -1; i--) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final double y = ((Integer) ks.get(i).get(1)).doubleValue();
			xybar += (x - xbar) * (y - ybar);// cov(x,y)
			xxbar += (x - xbar) * (x - xbar);// var(x)
		}
		if (xxbar > 0) {
			final double slope = xybar / xxbar; // pente
			final double intercept = ybar - slope * xbar;
			// more statistical analysis
			double a = 0.0;
			double b = 0.0;
			for (int i = n - 1; i > -1; i--) {
				final int x = ((Long) ks.get(i).get(0)).intValue();
				final double y = ((Integer) ks.get(i).get(1)).doubleValue();
				final double fit = slope * x + intercept;
				a += (y - fit) * (y - fit);
				b += (y - ybar) * (y - ybar);
			}
			final double r2 = b == 0 ? 1 : 1 - a / b;
			res[1] = r2;
			// / **
			// * gain max : kmax/2 <br>
			// * kmax théorique =k pour une dotation de 1 000 000 €
			// */
			// final double gainMax = 310 * n;
			// /**
			// * gain calculé en fonction de la droite de régression
			// */
			// final double gain = (((Long) ks.get(0).get(1)).longValue() //
			// - ((Long) ks.get(n - 1).get(1)).longValue()) / Tools.JOUR *
			// slope;
			// res[0] = (gain + gainMax) / (gainMax * 2);
			res[0] = (Math.PI / 2 + Math.atan(slope)) / Math.PI;
		}
		return res;
	}

	public double[] getPenteEloV0(final Participant participant) throws ApplicationException, IOException {
		final java.sql.Date deb = new java.sql.Date(getCourse().getDateCourse().getTime() - Tools.JOUR * 730);
		final StringBuilder sb = new StringBuilder(//
				"select participation.course_dateCourse, participation.elo?1 from participation join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and elo?1 is not null "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4))" //
						+ "and course.dateCourse>=?5 "//
						+ "and course.typecourse_uid=?6 "//
						+ "and courue=1 "//
						+ "order by course_dateCourse asc , course_numero asc;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", sb.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						Long.valueOf(deb.getTime()), // 5
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID() // 6
				}, -1);
		// transforme les dates en jours écoulés depuis datecourse - 2 ans
		for (int ix = 0; ix < ks.size(); ix++) {
			final Key k = ks.get(ix);
			k.set(0, ((Long) k.get(0) - deb.getTime()) / Tools.JOUR);
			if (ix > 0 && ((Long) ks.get(ix - 1).get(0)).longValue() == ((Long) k.get(0)).longValue())
				ks.remove(ix-- - 1);
		}
		final int n = ks.size();
		// première passe :calcul des moyennes
		double sumx = 0.0, sumy = 0.0;
		for (int i = 0; i < n; i++) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final int y = ((Integer) ks.get(i).get(1)).intValue();
			sumx += x;
			sumy += y;
		}
		final double xbar = sumx / n;
		final double ybar = sumy / n;
		// second pass: compute summary statistics
		double xxbar = 0.0, xybar = 0.0;
		for (int i = 0; i < n; i++) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final double y = ((Integer) ks.get(i).get(1)).doubleValue();
			xybar += (x - xbar) * (y - ybar);// cov(x,y)
			xxbar += (x - xbar) * (x - xbar);// var(x)
		}
		final double[] res = new double[] { 0.5, 1.0 };
		if (xxbar > 0) {
			final double slope = xybar / xxbar; // pente
			final double intercept = ybar - slope * xbar;
			// more statistical analysis
			double a = 0.0;
			double b = 0.0;
			for (int i = 0; i < n; i++) {
				final int x = ((Long) ks.get(i).get(0)).intValue();
				final double y = ((Integer) ks.get(i).get(1)).doubleValue();
				final double fit = slope * x + intercept;
				a += (y - fit) * (y - fit);
				b += (y - ybar) * (y - ybar);
			}
			final double r2 = b == 0 ? 1 : 1 - a / b;
			res[1] = r2;
			// / **
			// * gain max : kmax/2 <br>
			// * kmax théorique =k pour une dotation de 1 000 000 €
			// */
			// final double gainMax = 310 * n;
			// /**
			// * gain calculé en fonction de la droite de régression
			// */
			// final double gain = (((Long) ks.get(0).get(1)).longValue() //
			// - ((Long) ks.get(n - 1).get(1)).longValue()) / Tools.JOUR *
			// slope;
			// res[0] = (gain + gainMax) / (gainMax * 2);
			res[0] = (Math.PI / 2 + Math.atan(slope)) / Math.PI;
		}
		return res;
	}

	public double[] getPentePlace(final Participant participant) throws ApplicationException, IOException {
		final java.sql.Date deb = new java.sql.Date(getCourse().getDateCourse().getTime() - Tools.JOUR * 730);
		final StringBuilder sb = new StringBuilder(//
				"select participation.course_dateCourse, participation.place, course.nbParticipants from participation join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and elo?1 is not null "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4))" //
						+ "and course.dateCourse>=?5 "//
						+ "and course.typecourse_uid=?6 "//
						+ "and courue=1 "//
						+ "order by course_dateCourse asc , course_numero asc;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", sb.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						Long.valueOf(deb.getTime()), // 5
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID() // 6
				}, -1);
		// transforme les dates en jours écoulés depuis dateCourse - 2 ans
		// calcul le score : (1+nbPartants-place)/nbpartants
		// si plusieurs course le même jour --> moyenne des courses
		int nb = 1;
		for (int ix = 0; ix < ks.size(); ix++) {
			final Key k = ks.get(ix);
			k.set(0, ((Long) k.get(0) - deb.getTime()) / Tools.JOUR);
			if (k.get(1) == null)
				k.set(1, 0.0d);
			else
				k.set(1, //
						(1.0d + ((Integer) k.get(2)).doubleValue() - ((Integer) k.get(1)).doubleValue())//
								/ ((Integer) k.get(2)).doubleValue());
			if (ix > 0 && ((Long) ks.get(ix - 1).get(0)).longValue() == ((Long) k.get(0)).longValue()) {
				// même date
				ks.get(ix - 1).set(1, //
						((Double) ks.get(ix - 1).get(1)).doubleValue() + ((Double) k.get(1)).doubleValue());
				ks.remove(ix--);
				nb++;
			} else if (nb > 1) {
				ks.get(ix - 1).set(1, //
						((Double) ks.get(ix - 1).get(1)).doubleValue() / nb);
				nb = 1;
			}
		}
		final int n = ks.size();
		// première passe :calcul des moyennes
		double sumx = 0.0, sumy = 0.0;
		for (int i = 0; i < n; i++) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final double y = ((Double) ks.get(i).get(1)).doubleValue();
			sumx += x;
			sumy += y;
		}
		final double xbar = sumx / n;
		final double ybar = sumy / n;
		// second pass: compute summary statistics
		double xxbar = 0.0, xybar = 0.0;
		for (int i = 0; i < n; i++) {
			final int x = ((Long) ks.get(i).get(0)).intValue();
			final double y = ((Double) ks.get(i).get(1)).doubleValue();
			xybar += (x - xbar) * (y - ybar);// cov(x,y)
			xxbar += (x - xbar) * (x - xbar);// var(x)
		}
		final double[] res = new double[] { 0.5, 1.0 };
		if (xxbar > 0) {
			final double slope = xybar / xxbar; // pente
			final double intercept = ybar - slope * xbar;
			// more statistical analysis
			double a = 0.0;
			double b = 0.0;
			for (int i = 0; i < n; i++) {
				final int x = ((Long) ks.get(i).get(0)).intValue();
				final double y = ((Double) ks.get(i).get(1)).doubleValue();
				final double fit = slope * x + intercept;
				a += (y - fit) * (y - fit);
				b += (y - ybar) * (y - ybar);
			}
			final double r2 = b == 0 ? 1 : 1 - a / b;
			res[1] = r2;
			// / **
			// * gain max : kmax/2 <br>
			// * kmax théorique =k pour une dotation de 1 000 000 €
			// */
			// final double gainMax = 310 * n;
			// /**
			// * gain calculé en fonction de la droite de régression
			// */
			// final double gain = (((Long) ks.get(0).get(1)).longValue() //
			// - ((Long) ks.get(n - 1).get(1)).longValue()) / Tools.JOUR *
			// slope;
			// res[0] = (gain + gainMax) / (gainMax * 2);
			res[0] = (Math.PI / 2 + Math.atan(slope)) / Math.PI;
		}
		return res;
	}

	/**
	 * Place à l'arrivée
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="place"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getPlace() {
		return place;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:23:09
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param place
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public double[] getPlacements(final Participant participant) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder("select count(*), place  from participation join course on "//
				+ "participation.course_dateCourse =course.dateCourse AND "//
				+ "participation.course_rc = course.rc "//
				+ "where ?1_uid=?2 "//
				+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4)) "//
				+ "and course.typecourse_uid=?5 "//
				+ "and courue=1 group by place;");//
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", s.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						getCheval().getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse().getUID(), // 5
				}, -1);
		int total = 0;
		final double[] res = new double[PLACEMENTS];
		for (final Key k : ks)
			total += ((Integer) k.get(0)).intValue();
		for (final Key k : ks)
			if (k.get(1) != null) {
				final int ix = ((Integer) k.get(1)).intValue() - 1;
				if (ix < PLACEMENTS)
					res[ix] = ((Integer) k.get(0)).doubleValue() / total;
			}
		return res;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:23:09
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param place
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public long getPlacementsCheval(final int place) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder("select count (*) from participation join course on "//
				+ "participation.course_dateCourse =course.dateCourse AND "//
				+ "participation.course_rc = course.rc "//
				+ "where cheval_uid=?1 "//
				+ "and course.dateCourse<?2 "//
				+ "and course.typecourse_uid=?3 "//
				+ "and courue=1 "//
				+ "and place=?5;");//
		return ((Integer) execute("com.fsoudant.turf", s.toString(), new Object[] { //
				getCheval().getUID(), //
				Long.valueOf(getCourse().getDateCourse().getTime()), //
				getCourse().getTypeCourse().getUID(), //
				getCheval().getType().getUID(), place }, -1).get(0).get(0)).longValue();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:23:11
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param place
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public long getPlacementsEntraineur(final int place) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder("select count (*) from participation join course on "//
				+ "participation.course_dateCourse =course.dateCourse and "//
				+ "participation.course_rc = course.rc "//
				+ "where entraineur_uid=?1 "//
				+ "and course.dateCourse<?2 "//
				+ "and course.typecourse_uid=?3 "//
				+ "and (course.typeschevaux&?4)>0 "//
				+ "and courue=1 "//
				+ "and place=?5;");
		return getEntraineur() == null ? 0
				: ((Integer) execute("com.fsoudant.turf", s.toString(), new Object[] { //
						getEntraineur().getUID(), //
						Long.valueOf(getCourse().getDateCourse().getTime()), //
						getCourse().getTypeCourse().getUID(), //
						getCheval().getType().getUID(), place }, -1).get(0).get(0)).longValue();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:23:14
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param place
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public long getPlacementsJockey(final int place) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder("select count (*) from participation join course on \n"
				+ "participation.course_dateCourse =course.dateCourse and "//
				+ "participation.course_rc = course.rc "//
				+ "where jockey_uid=?1 "//
				+ "and course.dateCourse<?2 "//
				+ "and course.typecourse_uid=?3 "//
				+ "and (course.typeschevaux&?4)>0 "//
				+ "and courue=1 "//
				+ "and place=?5;");
		return getJockey() == null ? 0
				: ((Integer) execute("com.fsoudant.turf", s.toString(), new Object[] { //
						getJockey().getUID(), //
						Long.valueOf(getCourse().getDateCourse().getTime()), //
						getCourse().getTypeCourse().getUID(), //
						getCheval().getType().getUID(), place }, -1).get(0).get(0)).longValue();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 17:03:02
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param participant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public double[] getPlaces(final Participant participant) throws ApplicationException, IOException {
		final java.sql.Date deb = new java.sql.Date(getCourse().getDateCourse().getTime() - Tools.JOUR * 730);
		final StringBuilder sb = new StringBuilder(//
				"select participation.place, course.nbParticipants from participation join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4))" //
						+ "and course.dateCourse>=?5 "//
						+ "and course.typecourse_uid=?6 "//
						+ "and courue=1 "//
						+ "order by course_dateCourse desc , course_numero desc limit 7 ;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", sb.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						Long.valueOf(deb.getTime()), // 5
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID() // 6
				}, -1);
		final double[] res = new double[ks.size()];
		for (int ix = 0; ix < ks.size(); ix++) {
			final Key k = ks.get(ix);
			res[res.length - 1 - ix] = k.get(0) == null ? 0.0d : //
					(1.0d + ((Integer) k.get(1)).doubleValue() - ((Integer) k.get(0)).doubleValue())//
							/ ((Integer) k.get(1)).doubleValue();
		}
		return res;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 17:03:08
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public double[] getPlacesCheval() throws ApplicationException, IOException {
		if (placesCheval == null)
			placesCheval = getPlaces(getCheval());
		return placesCheval;
	}

	/**
	 * Handicap de poids
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="poids"
	 * @author: fsoudant
	 * @return Returns the Float.
	 */
	public Float getPoids() {
		return poids;
	}

	/**
	 * Getter of chevalProba.
	 *
	 * @Creation date: 3 avr. 2022 16:08:27
	 * @uml.property name="chevalProba"
	 * @author: fsoudant
	 * @return Returns the Float.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getProbabiliteCheval() throws IOException, ApplicationException {
		if (probabiliteCheval == null) {
			final int n = this.getCourse().getNbParticipants();
			if (n < 2)
				probabiliteCheval = Double.valueOf(0.5);
			else {
				double e = 0d;
				for (final Participation p : this.getCourse().getParticipations())
					if (p != this)
						e += 1d / (1d + Math.pow(10,
								(p.getEloPrecedentCheval().doubleValue() - this.getEloPrecedentCheval().doubleValue())
										/ Statique.D));
				probabiliteCheval = Double.valueOf(e / (n - 1));
			}
		}
		return probabiliteCheval;
	}

	/**
	 * Getter of entraineurProba.
	 *
	 * @Creation date: 3 avr. 2022 16:08:27
	 * @uml.property name="entraineurProba"
	 * @author: fsoudant
	 * @return Returns the Float.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getProbabiliteEntraineur() throws IOException, ApplicationException {
		if (probabiliteEntraineur == null) {
			final int n = this.getCourse().getParticipations().size();
			if (n < 2)
				probabiliteEntraineur = Double.valueOf(0.5);
			else {
				double e = 0d;
				for (final Participation p : this.getCourse().getParticipations())
					if (p != this)
						e += 1d / (1d + Math.pow(10, (p.getEloPrecedentEntraineur().doubleValue()
								- this.getEloPrecedentEntraineur().doubleValue()) / Statique.D));
				probabiliteEntraineur = Double.valueOf(e / (n - 1));
			}
		}
		return probabiliteEntraineur;
	}

	/**
	 * Getter of jockeyProba.
	 *
	 * @Creation date: 3 avr. 2022 16:08:27
	 * @uml.property name="jockeyProba"
	 * @author: fsoudant
	 * @return Returns the Float.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getProbabiliteJockey() throws IOException, ApplicationException {
		if (probabiliteJockey == null) {
			final int n = this.getCourse().getParticipations().size();
			if (n < 2)
				probabiliteJockey = Double.valueOf(0.5);
			else {
				double e = 0d;
				for (final Participation p : this.getCourse().getParticipations())
					if (p != this)
						e += 1d / (1d + Math.pow(10,
								(p.getEloPrecedentJockey().doubleValue() - this.getEloPrecedentJockey().doubleValue())
										/ Statique.D));
				probabiliteJockey = Double.valueOf(e / (n - 1));
			}
		}
		return probabiliteJockey;
	}

	/**
	 * Getter of redKm.
	 *
	 * @Creation date: 25 déc. 2021 22:45:25
	 * @uml.property name="redKm"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getRedKm() {
		return redKm;
	}

	/**
	 * Getter of residus2H.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="residus2H"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getResidus2H() {
		return residus2H;
	}

	/**
	 * SigmaFormeH du cheval avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getSigmaFormeH() throws ApplicationException, IOException {
		if (sigmaFormeH == null)
			sigmaFormeH = Double.valueOf(Math.sqrt(//
					Math.max(0.49, (getResidus2H() == null ? 0 : getResidus2H().doubleValue())//
							/ (getCoursesTotal() == 0 || getCoursesTotal().intValue() == 0 ? 0.49
									: getCoursesTotal().intValue()))));
		return sigmaFormeH;
	}

	/**
	 * Getter of specH.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="specH"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getSpecH() {
		return specH;
	}

	/**
	 * Getter of specJ.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="specJ"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getSpecJ() {
		return specJ;
	}

	/**
	 * SpecPrecedentH du cheval avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getSpecPrecedentH() throws ApplicationException, IOException {
		if (specPrecedentH == null)
			initStatsCheval(getCheval());
		return specPrecedentH;
	}

	/**
	 * Spec Thurstone du jockey avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getSpecPrecedentJ() throws ApplicationException, IOException {
		if (specPrecedentJ == null)
			getThetaPrecedentJ();
		return specPrecedentJ;
	}

	/**
	 * Spec Thurstone de l'entraîneur avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getSpecPrecedentT() throws ApplicationException, IOException {
		if (specPrecedentT == null)
			getThetaPrecedentT();
		return specPrecedentT;
	}

	/**
	 * Getter of specT.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="specT"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getSpecT() {
		return specT;
	}

	/**
	 * Taux de disqualification
	 *
	 * @Creation date: 17 déc. 2026 12:11:38
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Float getTauxDisqua() throws ApplicationException, IOException {
		if (tauxDisqua == null)
			initStatsCheval(getCheval());
		return tauxDisqua;
	}

	/**
	 * Taux de Non Classé
	 *
	 * @Creation date: 17 déc. 2026 12:12:05
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Float getTauxNC() throws ApplicationException, IOException {
		if (tauxNC == null)
			initStatsCheval(getCheval());
		return tauxNC;
	}

	/**
	 * Getter of temps.
	 *
	 * @Creation date: 25 déc. 2021 22:45:25
	 * @uml.property name="temps"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getTemps() {
		return temps;
	}

	/**
	 * Getter of thetaH.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="thetaH"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getThetaH() {
		return thetaH;
	}

	/**
	 * Getter of thetaJ.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="thetaJ"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getThetaJ() {
		return thetaJ;
	}

	/**
	 * ThetaPrecedentH du cheval avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getThetaPrecedentH() throws ApplicationException, IOException {
		if (thetaPrecedentH == null)
			initStatsCheval(getCheval());
		return thetaPrecedentH;
	}

	/**
	 * Theta Thurstone du jockey avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getThetaPrecedentJ() throws ApplicationException, IOException {
		if (thetaPrecedentJ == null) {
			final Double[] d = getThurstonePrecedent(getJockey(), "J");
			thetaPrecedentJ = d[0];
			specPrecedentJ = d[1];
			varPrecedentJ = d[2];
		}
		return thetaPrecedentJ;
	}

	/**
	 * Theta Thurstone de l'entraîneur avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getThetaPrecedentT() throws ApplicationException, IOException {
		if (thetaPrecedentT == null) {
			final Double[] d = getThurstonePrecedent(getEntraineur(), "T");
			thetaPrecedentT = d[0];
			specPrecedentT = d[1];
			varPrecedentT = d[2];
		}
		return thetaPrecedentT;
	}

	/**
	 * Getter of thetaT.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="thetaT"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getThetaT() {
		return thetaT;
	}

	/**
	 * Type de fer
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="typeFer"
	 * @author: fsoudant
	 * @return Returns the TypeFer.
	 */
	public TypeFer getTypeFer() {
		return typeFer;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUID()
	 * @uml.property name="x"
	 */
	@Override
	public Key getUID() {
		return new Key(course, numero);
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUIDName()
	 * @uml.property name="x"
	 */
	@Override
	public String[] getUIDName() {
		return new String[] { "course", "numero" };
	}

	/**
	 * Getter of val.
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="val"
	 * @author: fsoudant
	 * @return Returns the String.
	 */
	public Integer getVal() {
		return val;
	}

	/**
	 * Getter of varH.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varH"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarH() {
		return varH;
	}

	/**
	 * Getter of varJ.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varJ"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarJ() {
		return varJ;
	}

	/**
	 * VarPrecedentH du cheval avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getVarPrecedentH() throws ApplicationException, IOException {
		if (varPrecedentH == null)
			initStatsCheval(getCheval());
		return varPrecedentH;
	}

	/**
	 * Variance Thurstone du jockey avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getVarPrecedentJ() throws ApplicationException, IOException {
		if (varPrecedentJ == null)
			getThetaPrecedentJ();
		return varPrecedentJ;
	}

	/**
	 * Variance Thurstone de l'entraîneur avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getVarPrecedentT() throws ApplicationException, IOException {
		if (varPrecedentT == null)
			getThetaPrecedentT();
		return varPrecedentT;
	}

	/**
	 * Getter of varSpecH.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varSpecH"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarSpecH() {
		return varSpecH;
	}

	/**
	 * Getter of varSpecJ.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varSpecJ"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarSpecJ() {
		return varSpecJ;
	}

	/**
	 * VarSpecPrecedentH du cheval avant l'arrivée de la course
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Double getVarSpecPrecedentH() throws ApplicationException, IOException {
		if (varSpecPrecedentH == null)
			initStatsCheval(getCheval());
		return varSpecPrecedentH;
	}

	/**
	 * Getter of varSpecT.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varSpecT"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarSpecT() {
		return varSpecT;
	}

	/**
	 * Getter of varT.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="varT"
	 * @author: francoissoudant
	 * @return Returns the Double.
	 */
	public Double getVarT() {
		return varT;
	}

	public Integer getVersion() {
		return version;
	}

	/**
	 * Nbre de victoire lors des 10 dernières courses
	 *
	 * @Creation date: 17 déc. 2026 12:12:51
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Integer getVictoire_10() throws ApplicationException, IOException {
		if (victoire_10 == null)
			initStatsCheval(getCheval());
		return victoire_10;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 nov. 2024 17:42:52
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void razEloGain() throws IOException, ApplicationException {
		if (eloCheval != null || eloEntraineur != null || eloJockey != null || gainCheval != null
				|| gainEntraineur != null || gainJockey != null) {
			lock();
			eloCheval = null;
			eloEntraineur = null;
			eloJockey = null;
			gainCheval = null;
			gainEntraineur = null;
			gainJockey = null;
		}
	}

	/**
	 * Remise à zéro =null de tous les attributs Thurstone persistés.
	 *
	 * @Creation date: 18 déc. 2026 08:31:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void razThurstone() throws IOException, ApplicationException {
		if (thetaH != null || specH != null || varH != null || varSpecH != null || residus2H != null || thetaT != null
				|| specT != null || varT != null || varSpecT != null || thetaJ != null || specJ != null || varJ != null
				|| varSpecJ != null) {
			lock();
			thetaH = null;
			specH = null;
			varH = null;
			varSpecH = null;
			residus2H = null;
			thetaT = null;
			specT = null;
			varT = null;
			varSpecT = null;
			thetaJ = null;
			specJ = null;
			varJ = null;
			varSpecJ = null;
		}
	}

	/**
	 * Setter of cheval.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="cheval"
	 * @author: fsoudant
	 * @param cheval The cheval to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setCheval(final Cheval cheval) throws IOException, ApplicationException {
		if (Tools.notEquals(this.cheval, cheval)) {
			lock();
			this.cheval = cheval;
			if (cheval != null)
				getCourse().addTypeCheval(cheval.getType());
		}
	}

	/**
	 * Setter of corde.
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="corde"
	 * @author: fsoudant
	 * @param corde The corde to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setCorde(final Integer corde) throws IOException, ApplicationException {
		if (Tools.notEquals(this.corde, corde)) {
			lock();
			this.corde = corde;
		}
	}

	public void setCote(Float cote) throws IOException, ApplicationException {
		if (cote != null) {
			final int c = (int) ((cote.floatValue() + 0.005f) * 100);
			cote = Float.valueOf(c / 100.0f);
		}
		if (Tools.notEquals(this.cote, cote)) {
			lock();
			this.cote = cote;
		}
	}

	/**
	 * Setter of course.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="course"
	 * @author: fsoudant
	 * @param course The course to set.
	 */
	public void setCourse(final Course course) throws IOException, ApplicationException {
		if (Tools.notEquals(this.course, course)) {
			lock();
			this.course = course;
		}
	}

	/**
	 * Setter of distance.
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="distance"
	 * @author: fsoudant
	 * @param distance The distance to set.
	 */
	public void setDistance(final Integer distance) throws IOException, ApplicationException {
		if (Tools.notEquals(this.distance, distance)) {
			lock();
			this.distance = distance;
		}
	}

	/**
	 * Setter of entraineur.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="entraineur"
	 * @author: fsoudant
	 * @param entraineur The entraineur to set.
	 */
	public void setEntraineur(final Entraineur entraineur) throws IOException, ApplicationException {
		if (Tools.notEquals(this.entraineur, entraineur)) {
			lock();
			this.entraineur = entraineur;
		}
	}

	/**
	 * Setter of jockey.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="jockey"
	 * @author: fsoudant
	 * @param jockey The jockey to set.
	 */
	public void setJockey(final Jockey jockey) throws IOException, ApplicationException {
		if (Tools.notEquals(this.jockey, jockey)) {
			lock();
			this.jockey = jockey;
		}
	}

	/**
	 * Setter of place.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="place"
	 * @author: fsoudant
	 * @param place The place to set.
	 */
	public void setPlace(final Integer place) throws IOException, ApplicationException {
		if (Tools.notEquals(this.place, place)) {
			lock();
			this.place = place;
		}
	}

	/**
	 * Setter of poids.
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="poids"
	 * @author: fsoudant
	 * @param poids The poids to set.
	 */
	public void setPoids(final Float poids) throws IOException, ApplicationException {
		if (Tools.notEquals(this.poids, poids)) {
			lock();
			this.poids = poids;
		}
	}

	/**
	 * Setter of redKm.
	 *
	 * @Creation date: 25 déc. 2021 22:45:25
	 * @uml.property name="redKm"
	 * @author: fsoudant
	 * @param redKm The redKm to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setRedKm(final Integer redKm) throws IOException, ApplicationException {
		if (Tools.notEquals(this.redKm, redKm)) {
			lock();
			this.redKm = redKm;
		}
	}

	/**
	 * Setter of typeFer.
	 *
	 * @Creation date: 23 déc. 2021 19:55:00
	 * @uml.property name="typeFer"
	 * @author: fsoudant
	 * @param typeFer The typeFer to set.
	 */
	public void setTypeFer(final TypeFer typeFer) throws IOException, ApplicationException {
		if (Tools.notEquals(this.typeFer, typeFer)) {
			lock();
			this.typeFer = typeFer;
		}
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#setUID(java.lang.Object)
	 * @uml.property name="x"
	 */
	@Override
	public void setUID(final Object unUID) throws ApplicationException {
		course = (Course) ((Key) unUID).get(0);
		numero = (Integer) ((Key) unUID).get(1);
	}

	/**
	 * Setter of val.
	 *
	 * @Creation date: 25 déc. 2021 23:34:05
	 * @uml.property name="val"
	 * @author: fsoudant
	 * @param val The val to set.
	 */
	public void setVal(final Integer val) throws IOException, ApplicationException {
		if (Tools.notEquals(this.val, val)) {
			lock();
			this.val = val;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 22 févr. 2024 15:14:31
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param version
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setVersion(final Integer version) throws IOException, ApplicationException {
		if (Tools.notEquals(this.version, version)) {
			lock();
			this.version = version;
		}
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#toString()
	 * @uml.property name="x"
	 */
	@Override
	public String toString() {
		final StringBuilder s = new StringBuilder();
		try {
			s.append(getCourse().toString()).append(" --> ").append(numero).append(" ").append(getCheval()).toString();
		} catch (final Exception e) {
		}
		return s.toString();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:22:41
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	private Integer[] getEloGainPrecedent(final Participant participant) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder(
				"select participation.elo?1 ,participation.gain?1 from participation indexed by idx_participation_?1 join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and courue=1 "//
						+ "and course.typecourse_uid=?5 "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4))"//
						+ "order by course_dateCourse desc , course_rc desc limit 1;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", s.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID(), // 5
				}, -1);
		final Integer[] r = new Integer[] { Integer.valueOf(0), Integer.valueOf(0) };
		if (ks.size() > 0) {
			if (ks.get(0).get(0) != null)
				r[0] = (Integer) ks.get(0).get(0);
			if (ks.get(0).get(1) != null)
				r[1] = (Integer) ks.get(0).get(1);
		}
		return r;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 17:04:19
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	private double getGain() throws ApplicationException, IOException {
		return getCourse().getDotation() != null && getPlace() != null && getPlace().intValue() < 8 ? //
				getCourse().getDotation().intValue() * GAINS[getPlace().intValue() - 1] / 100 : 0;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 17:04:27
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private double getSa() throws IOException, ApplicationException {
		if (getCourse().isCourue() && Double.isNaN(sa))
			if (getPlace() == null || getPlace().intValue() > 99)
				// Cas 1 : disqualifié (galop, tombé, arrêté)
				// Cas 2 : non classé
				sa = 0d;
			else {
				final int n = getCourse().getNbParticipants();
				if (n <= 1)
					sa = 1d;
				else {
					final double base = (n - getPlace()) / (double) (n - 1);
					// Bonus pour le top 3
					final double bonus = switch (getPlace()) {
						case 1 -> 0.15;
						case 2 -> 0.10;
						case 3 -> 0.05;
						default -> 0.0;
					};
					sa = Math.min(1.0, base + bonus);
				}
			}
		return sa;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mai 2022 20:53:12
	 * @uml.property name="x"
	 * @author: Francois
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private double getSaOld() throws IOException, ApplicationException {
		if (getCourse().isCourue() && Double.isNaN(sa))
			if (getPlace() == null || getPlace().intValue() >= getCourse().getNbParticipants())
				sa = 0d;
			else {
				int p = getCourse().getNbPlaces();
				if (p < getCourse().getNbParticipants())
					// si il y a moins de placés que de participants, j'ajoute
					// un placé pour que le dernier placé ai un petit quelque
					// chose
					p++;
				if (EXP) {
					// score exponentielle
					sa = Math.pow(Statique.A, p - getPlace().intValue()) - 1;
					double d = 0d;
					for (int i = 1; i <= p; i++)
						d += Math.pow(Statique.A, p - i) - 1;
					sa /= d;
				} else
					// score linéaire
					sa = (p - getPlace().doubleValue()) / (p * (p - 1) / 2);
			}
		return sa;
	}

	/**
	 * Retourne les valeurs Thurstone précédentes (theta, spec, var, varSpec) du
	 * participant (Entraîneur ou Jockey) avant l'arrivée de la course. Le
	 * suffixe "T" ou "J" est substitué textuellement dans la requête, comme
	 * pour le pattern elo?1 existant. La variance est réouverte de 1-gamma² et
	 * plafonnée à VAR_THURSTONE_INIT.
	 *
	 * @Creation date: 18 déc. 2026 08:30:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	private Double[] getThurstonePrecedent(final Participant participant, final String suffixe)
			throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder(//
				"select participation.theta" + suffixe + ", participation.spec" + suffixe + ", participation.var"
						+ suffixe + ", participation.varSpec" + suffixe//
						+ " from participation indexed by idx_participation_?1 join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and courue=1 "//
						+ "and course.typecourse_uid=?5 "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4))"//
						+ "order by course_dateCourse desc , course_rc desc limit 1;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", s.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID(), // 5
				}, -1);
		final Double[] r = new Double[] { Double.valueOf(MU_THURSTONE), Double.valueOf(MU_THURSTONE), //
				Double.valueOf(VAR_THURSTONE_INIT), Double.valueOf(VAR_THURSTONE_INIT) };
		if (ks.size() > 0) {
			if (ks.get(0).get(0) != null)
				r[0] = Double.valueOf(((Number) ks.get(0).get(0)).doubleValue());
			if (ks.get(0).get(1) != null)
				r[1] = Double.valueOf(((Number) ks.get(0).get(1)).doubleValue());
			if (ks.get(0).get(2) != null)
				r[2] = Double.valueOf(Math.min(VAR_THURSTONE_INIT, //
						((Number) ks.get(0).get(2)).doubleValue() + 1 - GAMMA_THURSTONE * GAMMA_THURSTONE));
			if (ks.get(0).get(3) != null)
				r[3] = Double.valueOf(((Number) ks.get(0).get(3)).doubleValue());
		}
		return r;
	}

	private void initStatsCheval(final Participant participant) throws ApplicationException, IOException {
		final StringBuilder s = new StringBuilder(
				"select participation.elo?1, participation.gain?1, course_dateCourse, place, participation.thetaH, participation.specH, participation.varH, participation.varSpecH, participation.residus2H from participation indexed by idx_participation_?1 join course on "//
						+ "participation.course_dateCourse =course.dateCourse AND "//
						+ "participation.course_rc = course.rc "//
						+ "where ?1_uid=?2 "//
						+ "and courue=1 "//
						+ "and course.typecourse_uid=?5 "//
						+ "and (course.dateCourse<?3 or (course.dateCourse=?3 and course.rc<?4)) "//
						// + "and course.dateCourse >=(?3-31536000000) "
						+ "order by course_dateCourse desc , course_rc desc;");
		final CollectionSet<Key> ks = participant == null ? new CollectionSet<>()
				: execute("com.fsoudant.turf", s.toString(), new Object[] { //
						Tools.getClassName(participant.getClass()), // 1
						participant.getUID(), // 2
						Long.valueOf(getCourse().getDateCourse().getTime()), // 3
						getCourse().getRc(), // 4
						getCourse().getTypeCourse() == null ? null : getCourse().getTypeCourse().getUID(), // 5
				}, -1);
		// 0 : elo (Integer)
		// 1 : gain (Integer)
		// 2 : dateCourse (Long)
		// 3 : place (Integer)
		// 4 : thetaH (Double)
		// 5 : specH (Double)
		// 6 : varH (Double)
		// 7 : varSpecH (Double)
		// 8 : residus2H (Double)
		if (ks.size() == 0) {
			eloPrecedentCheval = Integer.valueOf(0);
			gainPrecedentCheval = Integer.valueOf(0);
			coursesTotal = Integer.valueOf(0);
			courses_12 = Integer.valueOf(0);
			joursDepuisDerniere = Integer.valueOf(-1);
			form_3 = Float.NaN;
			form_5 = Float.NaN;
			victoire_10 = Integer.valueOf(-1);
			tauxDisqua = Float.NaN;
			tauxNC = Float.NaN;
			thetaPrecedentH = Double.valueOf(MU_THURSTONE);
			specPrecedentH = Double.valueOf(MU_THURSTONE);
			varPrecedentH = Double.valueOf(VAR_THURSTONE_INIT);
			varSpecPrecedentH = Double.valueOf(VAR_THURSTONE_INIT);
			residus2PrecedentH = Double.valueOf(Math.sqrt(0.49));
		} else {
			eloPrecedentCheval = ks.get(0).get(0) == null ? Integer.valueOf(0) : (Integer) ks.get(0).get(0);
			gainPrecedentCheval = ks.get(0).get(1) == null ? Integer.valueOf(0) : (Integer) ks.get(0).get(1);
			coursesTotal = Integer.valueOf(ks.size());
			int n = 0;
			for (final Key k : ks)
				if (((Long) k.get(2)).longValue() + 31536000000L > getCourse().getDateCourse().getTime())
					n++;
			courses_12 = Integer.valueOf(n);
			joursDepuisDerniere = Integer
					.valueOf((int) ((getCourse().getDateCourse().getTime() - ((Long) ks.get(0).get(2)).longValue())
							/ Tools.JOUR));
			int m = 0;
			if (ks.size() < 3) {
				form_3 = Float.NaN;
				form_5 = Float.NaN;
			} else if (ks.size() < 5) {
				form_5 = Float.NaN;
				m = 3;
			} else
				m = 5;
			int som = 0;
			int i = 0;
			for (; i < m; i++) {
				if (ks.get(i).get(3) == null)
					// disqualifié -->place =nbre participants +2
					som += getCourse().getNbParticipants().intValue() + 2;
				else {
					som += ((Integer) ks.get(i).get(3)).intValue(); // place
					if (som >= 100)
						// si 100 --> non classé --> place = nbre participants
						// +1
						som += getCourse().getNbParticipants().intValue() - 99;
				}
				if (i == 2)
					// place moyenne sur les 3 dernières courses
					form_3 = Float.valueOf((float) som / 3);
			}
			if (i == 5)
				// place moyenne sur les 5 dernières courses
				form_5 = Float.valueOf((float) som / 5);
			int prem = 0;
			int disqu = 0;
			int nc = 0;
			i = 0;
			for (; i < ks.size(); i++) {
				final int p = ks.get(i).get(3) == null ? -1 : (Integer) ks.get(i).get(3);
				switch (p) {
					case -1:
						disqu++;
						break;
					case 1:
						if (i < 10)
							prem++;
						break;
					case 100:
						nc++;
						break;
				}
			}
			victoire_10 = Integer.valueOf(prem);
			tauxDisqua = Float.valueOf((float) disqu / i);
			tauxNC = Float.valueOf((float) nc / i);
			thetaPrecedentH = ks.get(0).get(4) == null ? Double.valueOf(MU_THURSTONE)//
					: Double.valueOf(((Number) ks.get(0).get(4)).doubleValue());
			specPrecedentH = ks.get(0).get(5) == null ? Double.valueOf(MU_THURSTONE)//
					: Double.valueOf(((Number) ks.get(0).get(5)).doubleValue());
			varPrecedentH = ks.get(0).get(6) == null ? Double.valueOf(VAR_THURSTONE_INIT)//
					: Double.valueOf(Math.min(VAR_THURSTONE_INIT, ((Number) ks.get(0).get(6)).doubleValue()//
							+ 1 - GAMMA_THURSTONE * GAMMA_THURSTONE));
			varSpecPrecedentH = ks.get(0).get(7) == null ? Double.valueOf(VAR_THURSTONE_INIT)//
					: Double.valueOf(((Number) ks.get(0).get(7)).doubleValue());
			residus2PrecedentH = Double
					.valueOf(ks.get(0).get(8) == null ? Math.sqrt(0.49) : ((Number) ks.get(0).get(8)).doubleValue());
		}
	}
}