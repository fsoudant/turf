/**
 *
 */
package com.fsoudant.turf.neural;

import java.io.IOException;
import java.io.PrintStream;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Properties;

import javax.activation.DataSource;
import javax.mail.util.ByteArrayDataSource;

import org.neuroph.core.Layer;
import org.neuroph.core.data.DataSet;
import org.neuroph.core.data.DataSetRow;
import org.neuroph.core.events.LearningEvent;
import org.neuroph.eval.ClassifierEvaluator;
import org.neuroph.eval.Evaluation;
import org.neuroph.eval.EvaluationResult;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.nnet.learning.DynamicBackPropagation;
import org.neuroph.util.TransferFunctionType;

import com.fsoudant.turf.Course;
import com.fsoudant.turf.Participation;
import com.fsoudant.turf.Statique;
import com.fsoudant.turf.TypeCourse;
import com.ipl.commun.HeureMinute;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.StringOutputStream;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Cr�� le 19 d�c. 2021
 */
/**
 * @author fsoudant
 * Cr�� le 3 mars 2022
 */
/**
 * @author fsoudant Cr�� le 3 mars 2022
 */
public class Pronostic2 {
	private static class Reseaux implements Comparable<Reseaux> {
		private final Integer ageMax;
		private final Integer ageMin;
		private MultiLayerPerceptron[] nets;
		private final TypeCourse typeCourse;
		private final Integer typesChevaux;

		public Reseaux(final Course course) throws IOException, ApplicationException {
			super();
			this.typeCourse = course.getTypeCourse();
			this.typesChevaux = course.getTypesChevaux();
			this.ageMin = course.getAgeMin();
			this.ageMax = course.getAgeMax();
		}

		public Reseaux(final Course course, final MultiLayerPerceptron[] nets)
				throws IOException, ApplicationException {
			this(course);
			this.nets = nets;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Comparable#compareTo(java.lang.Object)
		 * @uml.property name="x"
		 */
		@Override
		public int compareTo(final Reseaux o) {
			int r = this.typeCourse.compareTo(o.typeCourse);
			if (r == 0) {
				r = this.typesChevaux.compareTo(o.typesChevaux);
				if (r == 0) {
					r = this.ageMin.compareTo(o.ageMin);
					if (r == 0)
						r = this.ageMax.compareTo(o.ageMax);
				}
			}
			return r;
		}

		@Override
		public boolean equals(final Object o) {
			return o == null ? false : //
					o == this ? true : //
							!(o instanceof Reseaux) ? false : //
									Tools.notEquals(this.typeCourse, ((Reseaux) o).typeCourse) ? false : //
											Tools.notEquals(this.typesChevaux, ((Reseaux) o).typesChevaux) ? false
													: Tools.notEquals(this.ageMin, ((Reseaux) o).ageMin) ? false//
															: Tools.notEquals(this.ageMax, ((Reseaux) o).ageMax) ? false//
																	: true;
		}

		public MultiLayerPerceptron[] getNets() {
			return nets;
		}
	}

	private static class Resultat implements Comparable<Resultat> {
		private final double error;
		private final double[] in;
		private final int index;
		private final double score;

		public Resultat(final int index, final double score, final double error, final double[] in)
				throws IOException, ApplicationException {
			super();
			this.index = index;
			this.score = score;
			this.error = error;
			this.in = in;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Comparable#compareTo(java.lang.Object)
		 * @uml.property name="x"
		 */
		@Override
		public int compareTo(final Resultat o) {
			return new Double(o.score).compareTo(new Double(this.score));
		}

		@Override
		public boolean equals(final Object o) {
			return o == null ? false : //
					o == this ? true : //
							!(o instanceof Resultat) ? false : //
									this.score == ((Resultat) o).score;
		}

		@SuppressWarnings("unused")
		public double getError() {
			return error;
		}

		public double[] getIn() {
			return in;
		}

		public int getIndex() {
			return index;
		}

		public double getScore() {
			return score;
		}

		public String resultat2String(final Course course, final int place, final boolean full)
				throws IOException, ApplicationException {
			final int idx = getIndex();
			final Participation p = course.getParticipations().get(idx);
			int ix = 0;
			final StringBuilder sb = new StringBuilder();
			if (place == 1) {
				sb.append("place Nom              N°                 Score            ");
				if (full) {
					if (course.hasPoids())
						sb.append("Poid ");
					if (course.hasDistance())
						sb.append("Dist ");
					if (course.hasCorde())
						sb.append("Cord ");
					sb.append(" Nb Part ");
					if (Participation.probaCheval)
						sb.append("Elo  ");
					if (Participation.penteCheval)
						sb.append("Pent ");
					if (Participation.r2Cheval)
						sb.append("R2   ");
					if (Participation.placsCheval)
						sb.append("P7   P6   P5   P4   P3   P2   P1    ");
					sb.append("Nb Part   ");
					if (Participation.probaEntr)
						sb.append("Elo  ");
					if (Participation.penteEntr)
						sb.append("Pent ");
					if (Participation.r2Entr)
						sb.append("R2   ");
					sb.append("Nb Part     ");
					if (Participation.probaJock)
						sb.append("Elo  ");
					if (Participation.penteJock)
						sb.append("Pent ");
					if (Participation.r2Jock)
						sb.append("R2   ");
				}
				sb.append("\n");
			}
			sb.append(String.format(" %2d : %-15.15s (%2d) --> arrivé %2d (%.10f) : ", //
					place, //
					p.getCheval().toString(), //
					p.getNumero(), //
					p.getPlace() == null ? 0 : p.getPlace(), //
					getScore()));
			if (full) {
				if (course.hasPoids())
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (course.hasDistance())
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (course.hasCorde())
					sb.append(String.format(" %.2f", getIn()[ix++]));
				sb.append(String.format("  chev %2d", p.getParticipations(p.getCheval())));
				final int c = p.getPlacesCheval().length;
				if (Participation.probaCheval)
					sb.append(c > 0 ? String.format(" %.2f", getIn()[ix++]) : "     ");
				if (Participation.penteCheval)
					sb.append(c > 1 ? String.format(" %.2f", getIn()[ix++]) : "     ");
				if (Participation.r2Cheval)
					sb.append(c > 1 ? String.format(" %.2f", getIn()[ix++]) : "     ");
				if (Participation.placsCheval) {
					for (int i = c; i < 7; i++)
						sb.append("     ");
					for (int i = 0; i < c; i++)
						sb.append(String.format(" %.2f", getIn()[ix++]));
				}
				//
				sb.append(String.format("  entr %4d", p.getParticipations(p.getEntraineur())));
				if (Participation.probaEntr)
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (Participation.penteEntr)
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (Participation.r2Entr)
					sb.append(String.format(" %.2f", getIn()[ix++]));
				//
				sb.append(String.format("  jock %5d", p.getParticipations(p.getEntraineur())));
				if (Participation.probaJock)
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (Participation.penteJock)
					sb.append(String.format(" %.2f", getIn()[ix++]));
				if (Participation.r2Jock)
					sb.append(String.format(" %.2f", getIn()[ix++]));
			}
			return sb.toString();
		}

		@Override
		public String toString() {
			return String.valueOf(index) + " --> " + String.valueOf(score);
		}
	}

	private final CollectionSet<Reseaux> nets = new CollectionSet<>(Reseaux.class, true, true);
	private final StringOutputStream out;
	private final PrintStream ps;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 19 d�c. 2021 16:50:31
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param args
	 */
	public static void main(final String[] args) {
		final PrintStream stderr = System.err;
		final Properties pps = new Properties();
		Pronostic2 prono = null;
		try {
			Statique.connect();
			// pps.put("mail.tos",
			// "Francois.Soudant@gmail.com;Nico.Capon@free.fr");
			pps.put("mail.smtp.from", "Francois.Soudant@gmail.com");
			pps.put("mail.tos", "Francois.Soudant@gmail.com");
			while (true) {
				prono = new Pronostic2();
				prono.init();
				if (prono.out != null) {
					// ObjetPersistant.getConnexion().mailEnvoi(pps,
					// "Pronostics",
					// Tools.stringToHtmlString(prono.out.toString()),
					// "text/html;charset=ISO-8859-1", null);
					final ByteArrayDataSource bads = new ByteArrayDataSource(prono.out.getBytes(), "text");
					bads.setName("turf.txt");
					Tools.saveDatasSources(Tools.getDossierParDefaut(), new DataSource[] { bads });
				}
			}
		} catch (final Exception e) {
			e.printStackTrace();
			System.setErr(stderr);
			if (prono != null)
				try {
					// ObjetPersistant.getConnexion().mailEnvoi(pps, "erreur
					// Pronostics",
					// Tools.stringToHtmlString(prono.out.toString()),
					// "text/html;charset=ISO-8859-1", null);
					final ByteArrayDataSource bads = new ByteArrayDataSource(prono.out.getBytes(), "text");
					bads.setName("turf.txt");
					Tools.saveDatasSources(Tools.getDossierParDefaut(), new DataSource[] { bads });
				} catch (final Exception e1) {
					e1.printStackTrace();
				}
		}
		ObjetPersistant.deconnect();
		System.exit(0);
	}

	/**
	 * @throws IOException
	 * @throws ApplicationException
	 * @throws InterruptedException
	 * @throws KeyStoreException
	 * @throws NoSuchAlgorithmException
	 * @throws KeyManagementException
	 */
	public Pronostic2() throws ApplicationException, IOException, InterruptedException, KeyManagementException,
			NoSuchAlgorithmException, KeyStoreException {
		super();
		out = new StringOutputStream();
		out.writeUTF("<html><body><font size=\"1\" face=\"Bookman Old Style\">");
		ps = new PrintStream(out);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:06
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param course
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private MultiLayerPerceptron[] getNets(final Course course) throws IOException, ApplicationException {
		final Reseaux reseaux = nets.get(new Reseaux(course));
		MultiLayerPerceptron[] nets;
		if (reseaux != null)
			nets = reseaux.getNets();
		else {
			final boolean trace = false;
			nets = new MultiLayerPerceptron[8];
			final java.util.Date dd = Tools.currentUtilDate(Tools.DATE_FULL);
			if (trace)
				println(Tools.dateToString(dd, "dd/MM/yyyy HH:mm:ss"));
			final DataSet[] dataSets = new DataSet[8];
			for (final Course aCourse : course.getCourses(800)) {
				double poidsMin = 2000000d;
				double poidsMax = 0d;
				double poidsDiff = 0d;
				double distanceMin = 2000000d;
				double distanceMax = 0d;
				double distanceDiff = 0d;
				int cordeMax = 0;
				int maxPlace = 0;
				for (final Participation participation : aCourse.getParticipations()) {
					if (participation.getPlace() != null && participation.getPlace().intValue() > maxPlace)
						maxPlace = participation.getPlace().intValue();
					if (participation.getCorde() != null && participation.getCorde().intValue() > cordeMax)
						cordeMax = participation.getCorde().intValue();
					if (participation.getPoids() != null) {
						if (participation.getPoids().doubleValue() < poidsMin)
							poidsMin = participation.getPoids().doubleValue();
						if (participation.getPoids().doubleValue() > poidsMax)
							poidsMax = participation.getPoids().doubleValue();
					}
					if (participation.getDistance() != null) {
						if (participation.getDistance().doubleValue() < distanceMin)
							distanceMin = participation.getDistance().doubleValue();
						if (participation.getDistance().doubleValue() > distanceMax)
							distanceMax = participation.getDistance().doubleValue();
					}
				}
				distanceDiff = distanceMax - distanceMin;
				poidsDiff = poidsMax - poidsMin;
				/**
				 * création des dataSets
				 */
				for (final Participation participation : aCourse.getParticipations()) {
					int p = participation.getPlacesCheval().length;
					if (p > 7)
						p = 7;
					final DataSetRow r = new DataSetRow();
					r.setInput(participation.getInput(poidsMax, poidsDiff, distanceMax, distanceDiff, cordeMax));
					r.setDesiredOutput(new double[] { participation.getPlace() == null ? 0.0d
							: (1.0d + maxPlace - participation.getPlace().intValue())//
									/ maxPlace });
					if (dataSets[p] == null)
						dataSets[p] = new DataSet(r.getInput().length, 1);
					dataSets[p].add(r);
				}
			}
			for (int idx = 0; idx < dataSets.length; idx++) {
				if (dataSets[idx] == null)
					continue;
				dataSets[idx].shuffle();
				if (trace) {
					println(null);
					println("Training Set : " + String.valueOf(dataSets[idx].size()) + " participations ("
							+ String.valueOf(idx) + ")");
				}
				nets[idx] = new MultiLayerPerceptron(TransferFunctionType.SIGMOID, // SIGMOID
						// GAUSSIAN
						// couche d'entrée
						dataSets[idx].getInputSize(),
						// 1ère couche cachée
						dataSets[idx].getInputSize() * 46 / 30, // 25/30
						// 2nd couche cachée
						// dataSets[idx].getInputSize() * 15 / 30, //
						// couche de sortie
						1);
				nets[idx].setLearningRule(new DynamicBackPropagation());
				// nets[idx].connectInputsToOutputs();
				final DynamicBackPropagation learningRule = (DynamicBackPropagation) nets[idx].getLearningRule();
				learningRule.setLearningRate(0.5);// 0.5
				learningRule.setMaxError(0.01); // 0.03
				learningRule.setMaxIterations(5000);
				if (trace) {
					print("taille des couches de neurones :");
					for (final Layer l : nets[idx].getLayers()) {
						print(l.getNeuronsCount());
						print(" ");
					}
					println(null);
				}
				// add learning listener in order to print out training info
				if (trace)
					learningRule.addListener(event -> {
						final DynamicBackPropagation bp = (DynamicBackPropagation) event.getSource();
						if (event.getEventType().equals(LearningEvent.Type.LEARNING_STOPPED)) {
							println(null);
							println("Training completed in " + bp.getCurrentIteration() + " iterations");
							println("With total error " + bp.getTotalNetworkError() + '\n');
						} else if (bp.getCurrentIteration() % 100 == 0)
							println(String.format("Iteration: %4d | Network error: %-6.6f LearningRate: %-6.6f", //
									bp.getCurrentIteration(), //
									bp.getTotalNetworkError(), //
									bp.getLearningRate() //
							));
					});
				final boolean debug = false;
				if (debug) {
					final DataSet[] ds = dataSets[idx].createTrainingAndTestSubsets(0.7, 0.3);
					nets[idx].learn(ds[0]);
					// Evaluation.runFullEvaluation(nets[idx], ds[1]);
					final Evaluation evaluation = new Evaluation();
					// take only output column names here
					evaluation.addEvaluator(new ClassifierEvaluator.MultiClass(new String[] { "Score" }));
					final EvaluationResult res = evaluation.evaluate(nets[idx], ds[1]);
					print(res);
				} else
					nets[idx].learn(dataSets[idx]);
				final java.util.Date df = Tools.currentUtilDate(Tools.DATE_FULL);
				if (trace) {
					println(Tools.dateToString(df, "dd/MM/yyyy HH:mm:ss"));
					println(new HeureMinute(df.getTime() - dd.getTime()));
				}
			}
			this.nets.add(new Reseaux(course, nets));
		}
		return nets;
	}

	/**
	 * @throws IOException
	 * @throws ApplicationException
	 * @throws InterruptedException
	 * @throws KeyStoreException
	 * @throws NoSuchAlgorithmException
	 * @throws KeyManagementException
	 */
	private void init() throws ApplicationException, IOException, InterruptedException, KeyManagementException,
			NoSuchAlgorithmException, KeyStoreException {
		try {
			// final java.sql.Date deb = Tools.currentSqlDate();
			final java.sql.Date deb = Tools.getSqlDate(2022, 9, 15);
			// final java.sql.Date fin =new java.sql.Date(deb.getTime() +
			// Tools.JOUR);
			// final CanalTurf ct = new CanalTurf();
			// ct.makeArchive(deb);
			// ct.makeArchive(fin);
			final CollectionSet<Course> col = Course.getCourses(deb, deb);
			for (final Course course : col) {
				double poidsMin = 2000000d;
				double poidsMax = 0d;
				double poidsDiff = 0d;
				double distanceMin = 2000000d;
				double distanceMax = 0d;
				double distanceDiff = 0d;
				int cordeMax = 0;
				for (final Participation participation : course.getParticipations()) {
					if (participation.getCorde() != null && participation.getCorde().intValue() > cordeMax)
						cordeMax = participation.getCorde().intValue();
					if (participation.getPoids() != null) {
						if (participation.getPoids().doubleValue() < poidsMin)
							poidsMin = participation.getPoids().doubleValue();
						if (participation.getPoids().doubleValue() > poidsMax)
							poidsMax = participation.getPoids().doubleValue();
					}
					if (participation.getDistance() != null) {
						if (participation.getDistance().doubleValue() < distanceMin)
							distanceMin = participation.getDistance().doubleValue();
						if (participation.getDistance().doubleValue() > distanceMax)
							distanceMax = participation.getDistance().doubleValue();
					}
				}
				distanceDiff = distanceMax - distanceMin;
				poidsDiff = poidsMax - poidsMin;
				final MultiLayerPerceptron[] nets = getNets(course);
				final Resultat[] resultats = new Resultat[course.getNbParticipants()];
				for (int idx = 0; idx < course.getNbParticipants(); idx++) {
					int p = course.getParticipations().get(idx).getPlacesCheval().length;
					if (p > 7)
						p = 7;
					if (nets[p] == null)
						resultats[idx] = new Resultat(idx, 0.0d, 0.0d, new double[nets[p].getInputNeurons().size()]);
					else {
						final double[] in = course.getParticipations().get(idx).getInput(poidsMax, poidsDiff,
								distanceMax, distanceDiff, cordeMax);
						nets[p].setInput(in);
						nets[p].calculate();
						resultats[idx] = new Resultat(idx, nets[p].getOutput()[0],
								nets[p].getLearningRule().getTotalNetworkError(), in);
					}
				}
				// pronostics
				println(null);
				println(course.toString());
				// println(" Network error " +
				// String.valueOf(net.getLearningRule().getTotalNetworkError()));
				Arrays.sort(resultats);
				for (int idx = 0; idx < resultats.length; idx++) {
					final String r = resultats[idx].resultat2String(course, idx + 1, true);
					print(r);
					println(null);
				}
			}
		} finally {
			ps.close();
			out.writeUTF("</font></body></html>");
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:03
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param o
	 */
	private void print(final Object o) {
		ps.print(o);
		System.out.print(o);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 2 mars 2022 10:38:00
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param o
	 */
	private void println(final Object o) {
		if (o != null)
			print(o);
		print("\n");
	}
}
