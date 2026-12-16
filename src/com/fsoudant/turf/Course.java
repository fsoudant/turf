/**
 *
 */
package com.fsoudant.turf;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;

import org.neuroph.core.data.DataSet;
import org.neuroph.core.data.DataSetRow;

import com.fsoudant.turf.neural.Option;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 23 déc. 2021
 */
public class Course extends ObjetPersistant {
	private Integer ageMax;
	private Integer ageMin;
	private boolean courue;
	private java.sql.Date dateCourse;
	private Integer distance;
	private Integer dotation;
	private Hippodrome hippodrome;
	private transient double k = Double.NaN;
	private transient double kBase = Double.NaN;
	private Integer nbParticipants;
	private transient int nbPlaces = -1;
	private CollectionSet<Participation> participations = new CollectionSet<>(Participation.class, true, true,
			"participation", "course", null);
	private Integer poids;
	private Integer rc;
	private TypeCourse typeCourse;
	private Integer typesChevaux;
	private Integer version;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:26
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param hippodrome
	 * @param du
	 * @param numero
	 * @return
	 * @throws IOException
	 */
	public static Course getCourse(final java.sql.Date du, final Integer reunion, final Integer numero)
			throws IOException {
		try {
			return new Course()
					.retrieveSelf(new Key(du, Integer.valueOf(reunion.intValue() * 100 + numero.intValue())));
		} catch (final ApplicationException e) {
			return null;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 22:06:21
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param du
	 * @param reunion
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static CollectionSet<Course> getCourses(final java.sql.Date du, final Integer reunion)
			throws ApplicationException, IOException {
		return retrieveWhere(Course.class, "where dateCourse==?1 and rc>?2 and rc<?3", new Object[] { //
				Long.valueOf(du.getTime()), //
				Integer.valueOf(reunion.intValue() * 100), //
				Integer.valueOf(reunion.intValue() * 100 + 100) //
		}, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 janv. 2022 15:24:03
	 * @author: fsoudant
	 * @param le
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static CollectionSet<Course> getCourses(final java.sql.Date du, final java.sql.Date au,
			final boolean courueSeul) throws ApplicationException, IOException {
		return retrieveWhere(Course.class,
				"where dateCourse>=?1 and dateCourse<=?2" + (courueSeul ? " and courue=1" : ""),
				new Long[] { Long.valueOf(du.getTime()), Long.valueOf(au.getTime()) }, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 janv. 2022 15:23:57
	 * @author: fsoudant
	 * @param le
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static CollectionSet<Course> getCoursesDepuis(final java.sql.Date le)
			throws ApplicationException, IOException {
		return retrieveWhere(Course.class, "where dateCourse>=?1 order by typeCourse_uid",
				new Long[] { Long.valueOf(le.getTime()) }, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:36
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static java.sql.Date getDerniereDate() throws ApplicationException, IOException {
		final CollectionSet<Course> col = retrieveWhere(Course.class, "order by dateCourse desc", new Object[0], 1);
		return col.get(0).getDateCourse();
	}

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
	public static int getNbCourses(final java.sql.Date du, final java.sql.Date au, final boolean courueSeul)
			throws ApplicationException, IOException {
		return ((Integer) execute("com.fsoudant.turf",
				"select count(*) from course where dateCourse>=?1 and dateCourse<=?2"
						+ (courueSeul ? " and courue=1" : ""),
				new Long[] { Long.valueOf(du.getTime()), Long.valueOf(au.getTime()) }, -1).get(0).get(0)).intValue();
	}

	public static void main(final String... args) {
		try {
			// System.exit(0);
			Statique.connect();
			java.sql.Date deb = Tools.getSqlDate(2005, 8, 11);
			deb = Tools.getSqlDate(2012, 9, 22);
			System.out.println(deb.getTime());
			// System.exit(0);
			java.sql.Date fin = Tools.currentSqlDate();
			fin = Tools.getSqlDate(2026, 5, 29);
			int fois = 0;
			while (deb.before(fin)) {
				System.out.println(Tools.dateToString(deb, null));
				for (final Course course : Course.getCourses(deb, deb, false)) {
					course.majElo();
					course.majGain();
					course.lock();
					course.save();
				}
				System.gc();
				fois++;
				if (fois == 122) {
					fois = 0;
					ObjetPersistant.execute("com.fsoudant.turf", "pragma optimize;", null, 0);
					ObjetPersistant.deconnect();
					Statique.connect();
					// ObjetPersistant.execute("com.fsoudant.turf", "pragma
					// vacuum;", null, 0);
				}
				deb = new java.sql.Date(deb.getTime() + Tools.JOUR);
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 30 oct. 2024 05:55:05
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param args
	 */
	public static void main1(final String... args) {
		try {
			Statique.connect();
			java.sql.Date deb = Tools.getSqlDate(2005, 8, 11);
			final java.sql.Date fin = new java.sql.Date(Tools.currentSqlDate().getTime() + Tools.JOUR);
			final File f = new File(Tools.getDossierParDefaut(), "dateCourse.prp");
			if (f.exists()) {
				final byte[] buff = new byte[128];
				try (FileInputStream in = new FileInputStream(f)) {
					in.read(buff);
					in.close();
				}
				deb = Tools.stringToSqlDate(new String(buff));
			}
			deb = Tools.getSqlDate(2011, 4, 10);
			while (fin.getTime() > deb.getTime()) {
				System.out.println(Tools.dateToString(deb, null));
				try (FileOutputStream out = new FileOutputStream(f)) {
					out.write(Tools.dateToString(deb, null).getBytes());
					out.flush();
					out.close();
				}
				for (final Course course : Course.getCourses(deb, deb, false))
					if (course.isCourue()) {
						course.majElo();
						course.majGain();
						course.lock();
						course.save();
					}
				deb = new java.sql.Date(deb.getTime() + Tools.JOUR);
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	public static void main2(final String... args) {
		try {
			Statique.connect();
			java.sql.Date deb = Tools.getSqlDate(2005, 8, 11);
			System.out.println(deb.getTime());
			// System.exit(0);
			java.sql.Date fin = Tools.currentSqlDate();
			fin = Tools.getSqlDate(2006, 8, 11);
			final int[][] totaux = new int[30][2];
			while (deb.before(fin)) {
				System.out.println(Tools.dateToString(deb, null));
				for (final Course course : Course.getCourses(deb, deb, false))
					if (course.isCourue()) {
						int place = 1;
						for (final Participation _ : course.getParticipations())
							for (final Participation p : course.getParticipations())
								if (p.getPlace() != null && p.getPlace().intValue() == place) {
									place++;
									break;
								}
						place--;
						totaux[course.getParticipations().size()][0]++;
						totaux[course.getParticipations().size()][1] += place;
						// System.out.print(course.getTypeCourse());
						// System.out.print(" classés : ");
						// System.out.print(place);
						// System.out.print(" sur ");
						// System.out.println(course.getParticipations().size());
					}
				deb = new java.sql.Date(deb.getTime() + Tools.JOUR);
			}
			for (int i = 0; i < totaux.length; i++) {
				if (totaux[i][0] == 0)
					continue;
				System.out.print("Nbre de participants : ");
				System.out.print(i);
				System.out.print("  moyenne de classés : ");
				System.out.print(totaux[i][1] / totaux[i][0]);
				System.out.print(" pour ");
				System.out.print(totaux[i][0]);
				System.out.println(" courses ");
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	public static void main3(final String... args) {
		try {
			Statique.connect();
			for (final Course course : ObjetPersistant.retrieveWhere(Course.class, "typesChevaux",
					Integer.valueOf(0))) {
				for (final Participation p : course.getParticipations())
					course.addTypeCheval(p.getCheval().getType());
				course.save();
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	public Course() {
		super();
	}

	/**
	 * @param hippodrome
	 * @param date
	 * @param numero
	 * @throws InterruptedException
	 */
	public Course(final java.sql.Date date, final Integer reunion, final Integer numero) throws InterruptedException {
		super();
		this.dateCourse = date;
		this.rc = Integer.valueOf(reunion.intValue() * 100 + numero.intValue());
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:47
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param participation
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addParticipation(final Participation participation) throws IOException, ApplicationException {
		if (getParticipations().indexOf(participation) < 0) {
			lock();
			getParticipations().add(participation);
			setNbParticipants();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 janv. 2022 16:27:57
	 * @author: fsoudant
	 * @param typeCheval
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addTypeCheval(final TypeCheval typeCheval) throws IOException, ApplicationException {
		if (typeCheval != null) {
			final int v = getTypesChevaux() == null ? 0 : getTypesChevaux().intValue();
			setTypesChevaux(Integer.valueOf(v | typeCheval.getUID()));
		}
	}

	@Override
	public boolean beforeSave() {
		this.setNbParticipants();
		return true;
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
	public void createInputOutput(final DataSet dataSet) throws IOException, ApplicationException {
		final double k = 1.00d; // 0.95d;
		double placeMax = -Double.MAX_VALUE;
		double cordeMax = -Double.MAX_VALUE;
		double cordeMoy = 0;
		int cordeN = 0;
		double poidsMin = Double.MAX_VALUE;
		double poidsMax = -Double.MAX_VALUE;
		double poidsMoy = 0;
		int poidsN = 0;
		double distanceMin = Double.MAX_VALUE;
		double distanceMax = -Double.MAX_VALUE;
		double distanceMoy = 0;
		int distanceN = 0;
		double coteMin = Double.MAX_VALUE;
		double coteMax = -Double.MAX_VALUE;
		double coteMoy = 0;
		int coteN = 0;
		double ageMin = Double.MAX_VALUE;
		double ageMax = -Double.MAX_VALUE;
		double ageMoy = 0;
		int ageN = 0;
		double probabiliteChevalMin = Double.MAX_VALUE;
		double probabiliteChevalMax = -Double.MAX_VALUE;
		double probabiliteEntraineurMin = Double.MAX_VALUE;
		double probabiliteEntraineurMax = -Double.MAX_VALUE;
		double probabiliteJockeyMin = Double.MAX_VALUE;
		double probabiliteJockeyMax = -Double.MAX_VALUE;
		double gainChevalMin = Double.MAX_VALUE;
		double gainChevalMax = -Double.MAX_VALUE;
		double gainEntraineurMin = Double.MAX_VALUE;
		double gainEntraineurMax = -Double.MAX_VALUE;
		double gainJockeyMin = Double.MAX_VALUE;
		double gainJockeyMax = -Double.MAX_VALUE;
		for (final Participation participation : getParticipations()) {
			double v = participation.getPlace() == null ? getParticipations().size()
					: participation.getPlace().doubleValue();
			if (v > placeMax)
				placeMax = v;
			//
			if (Option.CORDE && hasCorde())
				if (participation.getCorde() != null) {
					v = participation.getCorde().doubleValue();
					if (v > cordeMax)
						cordeMax = v;
					cordeMoy += v;
					cordeN++;
				}
			if (Option.POIDS && hasPoids())
				if (participation.getPoids() != null) {
					v = participation.getPoids().doubleValue();
					if (v < poidsMin)
						poidsMin = v;
					if (v > poidsMax)
						poidsMax = v;
					poidsMoy += v;
					poidsN++;
				}
			if (Option.DISTANCE && hasDistance())
				if (participation.getDistance() != null) {
					v = participation.getDistance().doubleValue();
					if (v < distanceMin)
						distanceMin = v;
					if (v > distanceMax)
						distanceMax = v;
					distanceMoy += v;
					distanceN++;
				}
			//
			if (Option.COTE && participation.getCote() != null) {
				v = participation.getCote().doubleValue();
				if (v < coteMin)
					coteMin = v;
				if (v > coteMax)
					coteMax = v;
				coteMoy += v;
				coteN++;
			}
			//
			if (Option.AGE && participation.getAge() != null && participation.getAge().getAns() != null) {
				v = participation.getAge().getAns().doubleValue();
				if (v < ageMin)
					ageMin = v;
				if (v > ageMax)
					ageMax = v;
				ageMoy += v;
				ageN++;
			}
			//
			// si la course est courue (apprentissable du réseau)
			v = dataSet.getOutputSize() > 0 //
					? participation.getEloCheval().doubleValue()
					: participation.getProbabiliteCheval().doubleValue();
			if (v < probabiliteChevalMin)
				probabiliteChevalMin = v;
			if (v > probabiliteChevalMax)
				probabiliteChevalMax = v;
			v = dataSet.getOutputSize() > 0 //
					? participation.getEloEntraineur().doubleValue()
					: participation.getProbabiliteEntraineur().doubleValue();
			if (v < probabiliteEntraineurMin)
				probabiliteEntraineurMin = v;
			if (v > probabiliteEntraineurMax)
				probabiliteEntraineurMax = v;
			v = dataSet.getOutputSize() > 0 //
					? participation.getEloJockey().doubleValue()
					: participation.getProbabiliteJockey().doubleValue();
			if (v < probabiliteJockeyMin)
				probabiliteJockeyMin = v;
			if (v > probabiliteJockeyMax)
				probabiliteJockeyMax = v;
			//
			v = participation.getGainCheval().doubleValue();
			if (v < gainChevalMin)
				gainChevalMin = v;
			if (v > gainChevalMax)
				gainChevalMax = v;
			v = participation.getGainEntraineur().doubleValue();
			if (v < gainEntraineurMin)
				gainEntraineurMin = v;
			if (v > gainEntraineurMax)
				gainEntraineurMax = v;
			v = participation.getGainJockey().doubleValue();
			if (v < gainJockeyMin)
				gainJockeyMin = v;
			if (v > gainJockeyMax)
				gainJockeyMax = v;
		}
		if (placeMax < getNbParticipants())
			placeMax++;
		if (cordeN > 0)
			cordeMoy /= cordeN;
		if (poidsN > 0)
			poidsMoy /= poidsN;
		if (distanceN > 0)
			distanceMoy /= distanceN;
		if (coteN > 0)
			coteMoy /= coteN;
		if (ageN > 0)
			ageMoy /= ageN;
		final int passe = dataSet.getOutputSize() == 0 ? 1 : 1;
		for (int fois = 0; fois < passe; fois++)
			for (final Participation participation : getParticipations()) {
				final double[] out = dataSet.getOutputSize() == 0 ? null : new double[dataSet.getOutputSize()];
				final double[] in = new double[dataSet.getInputSize()];
				int ix = 0;
				int ixx = 0;
				// pour chaque participation (Cheval+Entraineur+Jockey) d'une
				// course
				/**
				 * impact de la position par rapport à la corde
				 */
				if (Option.CORDE && hasCorde())
					// impact de la position au départ
					// plus le numéro de corde est grand, MOINS les chances
					// de
					// gagner sont fortes
					in[ix++] = cordeMax < 0 || participation.getCorde() == null ? 0.5 * k //
							: Option.MOYENNE //
									? Statique.vm2k(participation.getCorde().doubleValue(), cordeMoy, k, true)
									: Statique.v2k(participation.getCorde().doubleValue(), cordeMax, 1d, k, true);
				/**
				 * impact du poids
				 */
				if (Option.POIDS && hasPoids())
					// plus le poids est grand, MOINS la chance de gagner
					// est
					// forte
					in[ix++] = poidsMax < 0 || poidsMin == poidsMax || participation.getPoids() == null //
							? 0.5 * k//
							: Option.MOYENNE //
									? Statique.vm2k(participation.getPoids().doubleValue(), poidsMoy, k, true)
									: Statique.v2k(participation.getPoids().doubleValue(), poidsMax, poidsMin, k, true);
				/**
				 * impact de la distance
				 */
				if (Option.DISTANCE && hasDistance())
					// plus la distance ajoutée est grande, MOINS la chance
					// de
					// gagner est forte
					in[ix++] = distanceMax < 0 || distanceMin == distanceMax || participation.getDistance() == null
							? 0.5 * k//
							: Option.MOYENNE
									? Statique.vm2k(participation.getDistance().doubleValue(), distanceMoy, k, true)
									: Statique.v2k(participation.getDistance().doubleValue(), distanceMax, distanceMin,
											k, true);
				/**
				 * impact de la cote
				 */
				if (Option.COTE)
					// plus la côte est grande, MOINS la chance de gagner est
					// forte
					in[ix++] = participation.getCote() == null//
							? 0.5 * k
							: Option.MOYENNE//
									? Statique.vm2k(participation.getCote().doubleValue(), coteMoy, k, true)
									: Statique.v2k( //
											participation.getCote().doubleValue(), coteMax, coteMin, k, true);
				if (Option.AGE)
					/**
					 * impact de l'age
					 */
					// plus l'age est grand, MOINS la chance de gagner est
					// forte
					in[ix++] = participation.getAge() == null || participation.getAge().getAns() == null //
							? 0.5 * k//
							: Option.MOYENNE//
									? Statique.vm2k(participation.getAge().getAns().doubleValue(), ageMoy, k, true)
									: Statique.v2k(participation.getAge().getAns().doubleValue(), ageMax, ageMin, k,
											true);
				/**
				 * impact du classement ELO ou de la probabilité
				 */
				// plus le score ELO est grand, PLUS la chance de gagner est
				// forte
				// plus la probabilité est grande, PLUS la chance de gagner
				// est forte
				if (Option.ELO_CHEVAL)
					in[ix++] = Statique.v2k(dataSet.getOutputSize() > 0 //
							? participation.getEloCheval()
							: participation.getProbabiliteCheval(), //
							probabiliteChevalMax, probabiliteChevalMin, k, false);
				if (Option.ELO_ENTRAIN)
					in[ix++] = Statique.v2k(dataSet.getOutputSize() > 0 //
							? participation.getEloEntraineur()
							: participation.getProbabiliteEntraineur(), //
							probabiliteEntraineurMax, probabiliteEntraineurMin, k, false);
				if (Option.ELO_JOCKEY)
					in[ix++] = Statique.v2k(dataSet.getOutputSize() > 0 //
							? participation.getEloJockey()
							: participation.getProbabiliteJockey(), //
							probabiliteJockeyMax, probabiliteJockeyMin, k, false);
				/**
				 * impact des gains
				 */
				// plus les gains sont grands, PLUS la chance de gagner est
				// forte
				if (Option.GAIN_CHEVAL)
					in[ix++] = Statique.v2k(participation.getGainCheval(), //
							gainChevalMax, gainChevalMin, k, false);
				if (Option.GAIN_ENTRAIN)
					in[ix++] = Statique.v2k(participation.getGainEntraineur(), //
							gainEntraineurMax, gainEntraineurMin, k, false);
				if (Option.GAIN_JOCKEY)
					in[ix++] = Statique.v2k(participation.getGainJockey(), //
							gainJockeyMax, gainJockeyMin, k, false);
				if (out != null)
					/**
					 * résultat (place)
					 */
					// plus la place est grande, MOINS les chances de gagner
					// sont importante
					out[ixx++] = Option.MOYENNE//
							? Statique.vm2k(participation.getPlace() == null ? placeMax : participation.getPlace(),
									placeMax / 2, k, true)
							: Statique.v2k(participation.getPlace() == null ? placeMax : participation.getPlace(),
									placeMax, 1d, k, true);
				for (int i = 0; i < ix; i++) {
					if (Double.isNaN(in[i]))
						System.out.println("bips isNaN");
					if (in[i] < 0.0d)
						System.out.println("bips <0");
					if (in[i] > 1.0d)
						System.out.println("bips >1");
				}
				dataSet.add(new DataSetRow(in, out));
			}
		// final DataSetRow dsr = new DataSetRow(in, out);
		// shuffle(dsr);
		// dataSet.add(dsr);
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
	public void createInputOutput2(final DataSet dataSet) throws IOException, ApplicationException {
		final double k = 1.00d; // 0.95d;
		double placeMax = -Double.MAX_VALUE;
		double cordeMax = -Double.MAX_VALUE;
		double cordeMoy = 0;
		int cordeN = 0;
		double poidsMin = Double.MAX_VALUE;
		double poidsMax = -Double.MAX_VALUE;
		double poidsMoy = 0;
		int poidsN = 0;
		double distanceMin = Double.MAX_VALUE;
		double distanceMax = -Double.MAX_VALUE;
		double distanceMoy = 0;
		int distanceN = 0;
		double coteMin = Double.MAX_VALUE;
		double coteMax = -Double.MAX_VALUE;
		double ageMin = Double.MAX_VALUE;
		double ageMax = -Double.MAX_VALUE;
		double ageMoy = 0;
		int ageN = 0;
		double probabiliteChevalMin = Double.MAX_VALUE;
		double probabiliteChevalMax = -Double.MAX_VALUE;
		double probabiliteEntraineurMin = Double.MAX_VALUE;
		double probabiliteEntraineurMax = -Double.MAX_VALUE;
		double probabiliteJockeyMin = Double.MAX_VALUE;
		double probabiliteJockeyMax = -Double.MAX_VALUE;
		double gainChevalMin = Double.MAX_VALUE;
		double gainChevalMax = -Double.MAX_VALUE;
		double gainEntraineurMin = Double.MAX_VALUE;
		double gainEntraineurMax = -Double.MAX_VALUE;
		double gainJockeyMin = Double.MAX_VALUE;
		double gainJockeyMax = -Double.MAX_VALUE;
		for (final Participation participation : getParticipations()) {
			double v = participation.getPlace() == null ? getParticipations().size()
					: participation.getPlace().doubleValue();
			if (v > placeMax)
				placeMax = v;
			//
			if (hasCorde())
				if (participation.getCorde() != null) {
					v = participation.getCorde().doubleValue();
					if (v > cordeMax)
						cordeMax = v;
					cordeMoy += v;
					cordeN++;
				}
			if (hasPoids())
				if (participation.getPoids() != null) {
					v = participation.getPoids().doubleValue();
					if (v < poidsMin)
						poidsMin = v;
					if (v > poidsMax)
						poidsMax = v;
					poidsMoy += v;
					poidsN++;
				}
			if (hasDistance())
				if (participation.getDistance() != null) {
					v = participation.getDistance().doubleValue();
					if (v < distanceMin)
						distanceMin = v;
					if (v > distanceMax)
						distanceMax = v;
					distanceMoy += v;
					distanceN++;
				}
			//
			if (false)
				if (participation.getCote() != null) {
					v = participation.getCote().doubleValue();
					if (v < coteMin)
						coteMin = v;
					if (v > coteMax)
						coteMax = v;
				}
			//
			if (participation.getAge() != null && participation.getAge().getAns() != null) {
				v = participation.getAge().getAns().doubleValue();
				if (v < ageMin)
					ageMin = v;
				if (v > ageMax)
					ageMax = v;
				ageMoy += v;
				ageN++;
			}
			//
			if (dataSet.getOutputSize() > 0) {
				// si la course est courue (apprentissable du réseau)
				v = participation.getEloCheval().doubleValue();
				if (v < probabiliteChevalMin)
					probabiliteChevalMin = v;
				if (v > probabiliteChevalMax)
					probabiliteChevalMax = v;
				v = participation.getEloEntraineur().doubleValue();
				if (v < probabiliteEntraineurMin)
					probabiliteEntraineurMin = v;
				if (v > probabiliteEntraineurMax)
					probabiliteEntraineurMax = v;
				v = participation.getEloJockey().doubleValue();
				if (v < probabiliteJockeyMin)
					probabiliteJockeyMin = v;
				if (v > probabiliteJockeyMax)
					probabiliteJockeyMax = v;
			} else {
				// course non courue : pronostics
				v = participation.getProbabiliteCheval().doubleValue();
				if (v < probabiliteChevalMin)
					probabiliteChevalMin = v;
				if (v > probabiliteChevalMax)
					probabiliteChevalMax = v;
				v = participation.getProbabiliteEntraineur().doubleValue();
				if (v < probabiliteEntraineurMin)
					probabiliteEntraineurMin = v;
				if (v > probabiliteEntraineurMax)
					probabiliteEntraineurMax = v;
				v = participation.getProbabiliteJockey().doubleValue();
				if (v < probabiliteJockeyMin)
					probabiliteJockeyMin = v;
				if (v > probabiliteJockeyMax)
					probabiliteJockeyMax = v;
			}
			//
			v = participation.getGainCheval().doubleValue();
			if (v < gainChevalMin)
				gainChevalMin = v;
			if (v > gainChevalMax)
				gainChevalMax = v;
			v = participation.getGainEntraineur().doubleValue();
			if (v < gainEntraineurMin)
				gainEntraineurMin = v;
			if (v > gainEntraineurMax)
				gainEntraineurMax = v;
			v = participation.getGainJockey().doubleValue();
			if (v < gainJockeyMin)
				gainJockeyMin = v;
			if (v > gainJockeyMax)
				gainJockeyMax = v;
		}
		if (placeMax < getNbParticipants())
			placeMax++;
		if (cordeN > 0)
			cordeMoy /= cordeN;
		if (poidsN > 0)
			poidsMoy /= poidsN;
		if (distanceN > 0)
			distanceMoy /= distanceN;
		if (ageN > 0)
			ageMoy /= ageN;
		final int passe = dataSet.getOutputSize() == 0 ? 1 : 1;
		for (int fois = 0; fois < passe; fois++) {
			final double[] out = dataSet.getOutputSize() == 0 ? null : new double[dataSet.getOutputSize()];
			final double[] in = new double[dataSet.getInputSize()];
			int ix = 0;
			int ixx = 0;
			// Collections.shuffle(getParticipations());
			for (final Participation participation : getParticipations()) {
				int i = ix;
				// pour chaque participation (Cheval+Entraineur+Jockey) d'une
				// course
				if (true)
					/**
					 * impact de la position par rapport à la corde
					 */
					if (hasCorde())
						// impact de la position au départ
						// plus le numéro de corde est grand, MOINS les chances
						// de
						// gagner sont fortes
						in[ix++] = cordeMax < 0 || participation.getCorde() == null ? 0.5 * k //
								// :
								// Statique.v2k(participation.getCorde().doubleValue(),
								// cordeMax, 1d, k, true);
								: Statique.vm2k(participation.getCorde().doubleValue(), cordeMoy, k, true);
				if (true)
					/**
					 * impact du poids
					 */
					if (hasPoids())
						// plus le poids est grand, MOINS la chance de gagner
						// est
						// forte
						in[ix++] = poidsMax < 0 || poidsMin == poidsMax || participation.getPoids() == null //
								? 0.5 * k//
								// :
								// Statique.v2k(participation.getPoids().doubleValue(),
								// poidsMax, poidsMin, k, true);
								: Statique.vm2k(participation.getPoids().doubleValue(), poidsMoy, k, true);
				if (true)
					/**
					 * impact de la distance
					 */
					if (hasDistance())
						// plus la distance ajoutée est grande, MOINS la chance
						// de
						// gagner est forte
						in[ix++] = distanceMax < 0 || distanceMin == distanceMax || participation.getDistance() == null
								? 0.5 * k//
								// :
								// Statique.v2k(participation.getDistance().doubleValue(),
								// distanceMax, distanceMin, k, true);
								: Statique.vm2k(participation.getDistance().doubleValue(), //
										distanceMoy, k, true);
				if (false)
					/**
					 * impact de la cote
					 */
					// plus la côte est grande, MOINS la chance de gagner est
					// forte
					in[ix++] = participation.getCote() == null//
							? 0.5 * k
							: Statique.v2k( //
									participation.getCote().doubleValue(), //
									coteMax, coteMin, k, true);
				if (true)
					/**
					 * impact de l'age
					 */
					// plus l'age est grand, MOINS la chance de gagner est
					// forte
					in[ix++] = participation.getAge() == null || participation.getAge().getAns() == null //
							? 0.5 * k//
							// :
							// Statique.v2k(participation.getAge().getAns().doubleValue(),
							// ageMax, ageMin, k, true);
							: Statique.vm2k(participation.getAge().getAns().doubleValue(), ageMoy, k, true);
				if (dataSet.getOutputSize() > 0) {
					/**
					 * impact du classement ELO
					 */
					// plus le score ELO est grand, PLUS la chance de gagner est
					// forte
					in[ix++] = Statique.v2k(participation.getEloCheval(), //
							probabiliteChevalMax, probabiliteChevalMin, k, false);
					in[ix++] = Statique.v2k(participation.getEloEntraineur(), //
							probabiliteEntraineurMax, probabiliteEntraineurMin, k, false);
					in[ix++] = Statique.v2k(participation.getEloJockey(), //
							probabiliteJockeyMax, probabiliteJockeyMin, k, false);
				} else {
					/**
					 * impact de la probabilité
					 */
					// plus la probabilité est grande, PLUS la chance de gagner
					// est forte
					in[ix++] = Statique.v2k(participation.getProbabiliteCheval(), //
							probabiliteChevalMax, probabiliteChevalMin, k, false);
					in[ix++] = Statique.v2k(participation.getProbabiliteEntraineur(), //
							probabiliteEntraineurMax, probabiliteEntraineurMin, k, false);
					in[ix++] = Statique.v2k(participation.getProbabiliteJockey(), //
							probabiliteJockeyMax, probabiliteJockeyMin, k, false);
				}
				/**
				 * impact des gains
				 */
				// plus les gains sont grands, PLUS la chance de gagner est
				// forte
				in[ix++] = Statique.v2k(participation.getGainCheval(), //
						gainChevalMax, gainChevalMin, k, false);
				in[ix++] = Statique.v2k(participation.getGainEntraineur(), //
						gainEntraineurMax, gainEntraineurMin, k, false);
				in[ix++] = Statique.v2k(participation.getGainJockey(), //
						gainJockeyMax, gainJockeyMin, k, false);
				if (out != null)
					/**
					 * résultat (place)
					 */
					// plus la place est grande, MOINS les chances de gagner
					// sont importante
					// out[ixx++] = Statique.v2k(participation.getPlace() ==
					// null ? placeMax : participation.getPlace(),
					// placeMax, 1d, k, true);
					out[ixx++] = Statique.vm2k(participation.getPlace() == null ? placeMax : participation.getPlace(),
							placeMax / 2, k, true);
				for (; i < ix; i++) {
					if (Double.isNaN(in[i]))
						System.out.println("bips isNaN");
					if (in[i] < 0.0d)
						System.out.println("bips <0");
					if (in[i] > 1.0d)
						System.out.println("bips >1");
				}
			}
			final DataSetRow dsr = new DataSetRow(in, out);
			shuffle(dsr);
			dataSet.add(dsr);
		}
	}

	/**
	 * Getter of ageMax.
	 *
	 * @Creation date: 15 f�vr. 2022 14:08:24
	 * @uml.property name="ageMax"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getAgeMax() {
		return ageMax;
	}

	/**
	 * Getter of ageMin.
	 *
	 * @Creation date: 15 f�vr. 2022 14:08:24
	 * @uml.property name="ageMin"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getAgeMin() {
		return ageMin;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:16
	 * @author: fsoudant
	 * @param course
	 * @param max
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public CollectionSet<Course> getCourses(final int max) throws ApplicationException, IOException {
		return retrieveWhere(Course.class,
				"where typeCourse_uid=?1 and typesChevaux=?2 and ageMin>=?3 and ageMax<=?4 and dateCourse<?5"
						+ " order by nbParticipants asc, dateCourse desc limit ?6",
				new Object[] { //
						Byte.valueOf(//
								this.getTypeCourse().getUID()), //
						this.getTypesChevaux(), //
						this.getAgeMin(), //
						this.getAgeMax(), //
						Long.valueOf(this.getDateCourse().getTime()), //
						Integer.valueOf(max)//
				}, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:16
	 * @author: fsoudant
	 * @param course
	 * @param max
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public CollectionSet<Course> getCourses(final int nbParticipants, final int max)
			throws ApplicationException, IOException {
		return retrieveWhere(Course.class, "where courue=1 "//
				+ "and typeCourse_uid=?1 "//
				+ "and typesChevaux=?2 "//
				+ "and ageMin>=?3 "//
				+ "and ageMax<=?4 "//
				+ "and dateCourse<?5 "//
				// and nbParticipants>=?6"
				// + " order by nbParticipants asc, dateCourse desc limit ?7",
				+ " order by dateCourse desc,nbParticipants desc limit ?7",
				new Object[] { //
						Byte.valueOf(//
								this.getTypeCourse().getUID()), //
						this.getTypesChevaux(), //
						this.getAgeMin(), //
						this.getAgeMax(), //
						Long.valueOf(this.getDateCourse().getTime()), //
						Integer.valueOf(nbParticipants), //
						Integer.valueOf(max)//
				}, -1);
	}

	/**
	 * Getter of date.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="date"
	 * @author: fsoudant
	 * @return Returns the java.sql.Date.
	 */
	public java.sql.Date getDateCourse() {
		return dateCourse;
	}

	/**
	 * Getter of distance.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="distance"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getDistance() {
		return distance;
	}

	/**
	 * Getter of dotation.
	 *
	 * @Creation date: 24 d�c. 2021 18:28:01
	 * @uml.property name="dotation"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getDotation() {
		return dotation;
	}

	/**
	 * Getter of hippodrome.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="hippodrome"
	 * @author: fsoudant
	 * @return Returns the Hippodrome.
	 */
	public Hippodrome getHippodrome() throws IOException, ApplicationException {
		if (hippodrome != null && !hippodrome.isConsistant())
			hippodrome = hippodrome.retrieveSelf();
		return hippodrome;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:49
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @return
	 */
	public int getInputLen() {
		int c = 0;
		if (Option.CORDE && hasCorde())
			c++;
		if (Option.POIDS && hasPoids())
			c++;
		if (Option.DISTANCE && hasDistance())
			c++;
		if (Option.COTE)
			c++;
		if (Option.AGE)
			c++;
		if (Option.ELO_CHEVAL)
			c++;
		if (Option.ELO_ENTRAIN)
			c++;
		if (Option.ELO_JOCKEY)
			c++;
		if (Option.GAIN_CHEVAL)
			c++;
		if (Option.GAIN_ENTRAIN)
			c++;
		if (Option.GAIN_JOCKEY)
			c++;
		return c;
	}

	public double getKBase() {
		if (Double.isNaN(kBase)) {
			double coefCategorie = 1.0;
			if (getDotation() != null && getDotation() > 0) {
				final double logD = Math.log10(Math.max(1000, getDotation()));
				coefCategorie = 0.8 + (logD - 3.0) * 0.4;
				coefCategorie = Math.min(1.6, Math.max(0.8, coefCategorie));
			}
			kBase = Statique.K * coefCategorie;
		}
		return kBase;
	}

	public double getKOld() {
		if (Double.isNaN(k))
			k = getDotation() == null || getDotation().intValue() < 1000 ? Statique.K
					: Math.log(this.getDotation().doubleValue()) * 5;
		return k;
	}

	public int getMaxPartants() {
		int v;
		switch (getTypeCourse().getUID()) {
			case 1: // haies
				v = 30;
				break;
			case 2:// plat
				v = 40;
				break;
			case 3:// steeple
				v = 50;
				break;
			case 0: // cross
			case 4:// trot attelé
			case 5:// trot monté
			default:
				v = 25;
				break;
		}
		return v;
	}

	/**
	 * dénormalisation (getParticipations().size() peut suffire) mais
	 * essentielle pour les requête à la base de données
	 *
	 * @Creation date: 16 mai 2022 15:06:16
	 * @author: Francois
	 * @return
	 */
	public Integer getNbParticipants() {
		return nbParticipants;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 févr. 2024 14:27:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public int getNbPlaces() throws IOException, ApplicationException {
		if (nbPlaces < 0) {
			nbPlaces = 0;
			for (final Participation p : getParticipations())
				if (p.getPlace() != null && p.getPlace().intValue() < 100)
					nbPlaces++;
		}
		return nbPlaces;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 oct. 2024 20:30:49
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param numero
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Participation getParticipation(final Integer numero) throws IOException, ApplicationException {
		int ix = 0;
		for (; ix < getParticipations().size(); ix++)
			if (getParticipations().get(ix).getNumero() != null
					&& Tools.equals(getParticipations().get(ix).getNumero(), numero))
				break;
		return ix == getParticipations().size() ? null : getParticipations().get(ix);
	}

	/**
	 * Getter of participations.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="participations"
	 * @author: fsoudant
	 * @return Returns the CollectionSet<Participation>.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public CollectionSet<Participation> getParticipations() throws IOException, ApplicationException {
		if (!participations.isConsistant()) {
			participations = retrieveSelf(participations);
			setNbParticipants();
		}
		return participations;
	}

	/**
	 * Getter of poids.
	 *
	 * @Creation date: 25 d�c. 2021 19:41:04
	 * @uml.property name="poids"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getPoids() {
		return poids;
	}

	public Integer getRc() {
		return rc;
	}

	/**
	 * Getter of typeCourse.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="typeCourse"
	 * @author: fsoudant
	 * @return Returns the TypeCourse.
	 */
	public TypeCourse getTypeCourse() {
		return typeCourse;
	}

	/**
	 * Getter of typesChevaux.
	 *
	 * @Creation date: 17 janv. 2022 16:10:33
	 * @uml.property name="typesChevaux"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getTypesChevaux() {
		return typesChevaux;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUID()
	 * @uml.property name="x"
	 */
	@Override
	public Key getUID() {
		return new Key(dateCourse, rc);
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUIDName()
	 * @uml.property name="x"
	 */
	@Override
	public String[] getUIDName() {
		return new String[] { "dateCourse", "rc" };
	}

	public Integer getVersion() {
		return version;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:46
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @return
	 */
	public boolean hasCorde() {
		switch (getTypeCourse().getUID()) {
			case 2: // plat
				return true;
			default:
				return false;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:41
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @return
	 */
	public boolean hasDistance() {
		switch (getTypeCourse().getUID()) {
			case 4: // trot mont�
			case 5: // trote attel�
				return true;
			default:
				return false;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:36
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @return
	 */
	public boolean hasPoids() {
		switch (getTypeCourse().getUID()) {
			case 0: // cross
			case 1: // haies
			case 2: // plat
			case 3: // steeple chase
			case 5:// trot mont�
				return true;
			default:
				return false;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 16 avr. 2022 11:32:30
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public boolean isCourue() throws IOException, ApplicationException {
		return courue;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 16 avr. 2022 11:48:03
	 * @author: fsoudant
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void majElo() throws IOException, ApplicationException {
		for (final Participation p : getParticipations())
			try {
				p.getEloCheval();
				p.getEloEntraineur();
				p.getEloJockey();
			} catch (final Exception e) {
				e.printStackTrace();
				throw e;
			}
	}

	public void majGain() throws IOException, ApplicationException {
		for (final Participation p : getParticipations()) {
			p.getGainCheval();
			p.getGainEntraineur();
			p.getGainJockey();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 févr. 2024 11:34:40
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param idx
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void removeParticipation(final int idx) throws IOException, ApplicationException {
		lock();
		getParticipations().remove(idx);
		setNbParticipants();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:12:47
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param participation
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void removeParticipation(final Participation participation) throws IOException, ApplicationException {
		lock();
		getParticipations().remove(participation);
		setNbParticipants();
	}

	/**
	 * Setter of ageMax.
	 *
	 * @Creation date: 15 f�vr. 2022 14:08:24
	 * @uml.property name="ageMax"
	 * @author: fsoudant
	 * @param ageMax The ageMax to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setAgeMax(final Integer ageMax) throws IOException, ApplicationException {
		if (Tools.notEquals(this.ageMax, ageMax)) {
			lock();
			this.ageMax = ageMax;
		}
	}

	/**
	 * Setter of ageMin.
	 *
	 * @Creation date: 15 f�vr. 2022 14:08:24
	 * @uml.property name="ageMin"
	 * @author: fsoudant
	 * @param ageMin The ageMin to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setAgeMin(final Integer ageMin) throws IOException, ApplicationException {
		if (Tools.notEquals(this.ageMin, ageMin)) {
			lock();
			this.ageMin = ageMin;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 avr. 2022 10:21:41
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void setAges() throws IOException, ApplicationException {
		int ageMin = 100;
		int ageMax = 0;
		for (final Participation p : getParticipations())
			if (p.getAge() != null && p.getAge().getAns() != null) {
				final int a = p.getAge().getAns().intValue();
				if (a < ageMin)
					ageMin = a;
				if (a > ageMax)
					ageMax = a;
			}
		if (ageMin < 2 || ageMin == 100)
			ageMin = 2;
		if (ageMax == 0 || ageMax > 100)
			ageMax = 100;
		else if (ageMax < 2)
			ageMax = 2;
		this.setAgeMin(Integer.valueOf(ageMin));
		this.setAgeMax(Integer.valueOf(ageMax));
	}

	public void setCourue(final boolean courue) throws IOException, ApplicationException {
		if (this.courue != courue) {
			lock();
			this.courue = courue;
		}
	}

	/**
	 * Setter of date.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="date"
	 * @author: fsoudant
	 * @param date The date to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setDate(final java.sql.Date date) throws IOException, ApplicationException {
		if (Tools.notEquals(this.dateCourse, date)) {
			lock();
			this.dateCourse = date;
		}
	}

	/**
	 * Setter of distance.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="distance"
	 * @author: fsoudant
	 * @param distance The distance to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setDistance(final Integer distance) throws IOException, ApplicationException {
		if (Tools.notEquals(this.distance, distance)) {
			lock();
			this.distance = distance;
		}
	}

	/**
	 * Setter of dotation.
	 *
	 * @Creation date: 24 d�c. 2021 18:28:01
	 * @uml.property name="dotation"
	 * @author: fsoudant
	 * @param dotation The dotation to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setDotation(final Integer dotation) throws IOException, ApplicationException {
		if (Tools.notEquals(this.dotation, dotation)) {
			lock();
			this.dotation = dotation;
		}
	}

	/**
	 * Setter of hippodrome.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="hippodrome"
	 * @author: fsoudant
	 * @param hippodrome The hippodrome to set.
	 */
	public void setHippodrome(final Hippodrome hippodrome) throws IOException, ApplicationException {
		if (Tools.notEquals(this.hippodrome, hippodrome)) {
			lock();
			this.hippodrome = hippodrome;
		}
	}

	/**
	 * Setter of poids.
	 *
	 * @Creation date: 25 d�c. 2021 19:41:04
	 * @uml.property name="poids"
	 * @author: fsoudant
	 * @param poids The poids to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setPoids(final Integer poids) throws IOException, ApplicationException {
		if (Tools.notEquals(this.poids, poids)) {
			lock();
			this.poids = poids;
		}
	}

	/**
	 * Setter of typeCourse.
	 *
	 * @Creation date: 24 d�c. 2021 11:35:43
	 * @uml.property name="typeCourse"
	 * @author: fsoudant
	 * @param typeCourse The typeCourse to set.
	 */
	public void setTypeCourse(final TypeCourse typeCourse) throws IOException, ApplicationException {
		if (Tools.notEquals(this.typeCourse, typeCourse)) {
			lock();
			this.typeCourse = typeCourse;
		}
	}

	/**
	 * Setter of typesChevaux.
	 *
	 * @Creation date: 17 janv. 2022 16:10:33
	 * @uml.property name="typesChevaux"
	 * @author: fsoudant
	 * @param typesChevaux The typesChevaux to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setTypesChevaux(final Integer typesChevaux) throws IOException, ApplicationException {
		if (Tools.notEquals(this.typesChevaux, typesChevaux)) {
			lock();
			this.typesChevaux = typesChevaux;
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
		dateCourse = (java.sql.Date) ((Key) unUID).get(0);
		rc = (Integer) ((Key) unUID).get(1);
	}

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
			s.append(getHippodrome())//
					.append(' ').append(String.valueOf(getParticipations().size())).append(" partants de ")//
					.append(ageMin);
			if (ageMin.intValue() != ageMax.intValue())
				s.append(" à ").append(ageMax);
			s.append(" ans (").append(getTypeCourse()).append(' ').append(getTypesChevaux())//
					.append(") le ").append(Tools.dateToString(getDateCourse(), null))//
					.append(" course numéro ").append(getRc());
		} catch (final Exception e) {
		}
		return s.toString();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 17:06:45
	 * @uml.property name="x"
	 * @author: francoissoudant
	 */
	private void setNbParticipants() {
		try {
			if (Tools.notEquals(this.nbParticipants, this.getParticipations().size())) {
				lock();
				this.nbParticipants = this.getParticipations().size();
			}
		} catch (IOException | ApplicationException e) {
			throw new Error(e);
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 nov. 2024 15:06:24
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param data
	 */
	private void shuffle(final DataSetRow data) {
		if (data.getDesiredOutput() != null) {
			final int s = this.getMaxPartants();
			final int l = getInputLen();
			final Random r = new Random();
			for (int n = 0; n < s; n++) {
				final int o = r.nextInt(s);
				if (o != n) {
					if (data.getDesiredOutput() != null) {
						final double v = data.getDesiredOutput()[n];
						data.getDesiredOutput()[n] = data.getDesiredOutput()[o];
						data.getDesiredOutput()[o] = v;
					}
					for (int x = 0; x < l; x++) {
						final double v = data.getInput()[n * l + x];
						data.getInput()[n * l + x] = data.getInput()[o * l + x];
						data.getInput()[o * l + x] = v;
					}
				}
			}
		}
	}
}