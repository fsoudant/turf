/**
 *
 */
package com.fsoudant.turf.neural;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import org.neuroph.core.data.DataSet;
import org.neuroph.core.events.LearningEvent;
import org.neuroph.core.input.WeightedSum;
import org.neuroph.eval.ClassifierEvaluator;
import org.neuroph.eval.Evaluation;
import org.neuroph.eval.EvaluationResult;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.nnet.learning.BackPropagation;
import org.neuroph.nnet.learning.DynamicBackPropagation;
import org.neuroph.util.NeuronProperties;
import org.neuroph.util.TransferFunctionType;

import com.fsoudant.turf.Course;
import com.fsoudant.turf.Participation;
import com.fsoudant.turf.Statique;
import com.fsoudant.turf.TypeCourse;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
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
public class Pronostic {
	private static class CourseChevauxNet implements Comparable<CourseChevauxNet> {
		private final Integer ageMax;
		private final Integer ageMin;
		private final Integer nbPartants;
		private MultiLayerPerceptron net;
		private final TypeCourse typeCourse;
		private final Integer typesChevaux;

		public CourseChevauxNet(final Course course) throws IOException, ApplicationException {
			super();
			this.typeCourse = course.getTypeCourse();
			this.typesChevaux = course.getTypesChevaux();
			this.ageMin = course.getAgeMin();
			this.ageMax = course.getAgeMax();
			this.nbPartants = Integer.valueOf(course.getParticipations().size());
		}

		public CourseChevauxNet(final Course course, final MultiLayerPerceptron net)
				throws IOException, ApplicationException {
			this(course);
			this.net = net;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Comparable#compareTo(java.lang.Object)
		 * @uml.property name="x"
		 */
		@Override
		public int compareTo(final CourseChevauxNet o) {
			int r = this.typeCourse.compareTo(o.typeCourse);
			if (r == 0) {
				r = this.typesChevaux.compareTo(o.typesChevaux);
				if (r == 0) {
					r = this.ageMin.compareTo(o.ageMin);
					if (r == 0)
						r = this.ageMax.compareTo(o.ageMax);
					if (r == 0)
						r = this.nbPartants.compareTo(o.nbPartants);
				}
			}
			return r;
		}

		@Override
		public boolean equals(final Object o) {
			return o == null ? false : //
					o == this ? true : //
							!(o instanceof CourseChevauxNet) ? false : //
									Tools.notEquals(this.typeCourse, ((CourseChevauxNet) o).typeCourse) ? false : //
											Tools.notEquals(this.typesChevaux, ((CourseChevauxNet) o).typesChevaux)
													? false
													: Tools.notEquals(this.ageMin, ((CourseChevauxNet) o).ageMin)
															? false
															: Tools.notEquals(this.ageMax,
																	((CourseChevauxNet) o).ageMax)
																			? false
																			: Tools.notEquals(this.nbPartants,
																					((CourseChevauxNet) o).nbPartants)
																							? false
																							: true;
		}

		/**
		 * Getter of net.
		 *
		 * @Creation date: 6 f�vr. 2022 18:50:52
		 * @uml.property name="net"
		 * @author: fsoudant
		 * @return Returns the MultiLayerPerceptron.
		 */
		public MultiLayerPerceptron getNet() {
			return net;
		}

		@Override
		public String toString() {
			return typeCourse.toString() + "  " + typesChevaux.toString();
		}
	}

	private final double[] lr = new double[2];
	private final CollectionSet<CourseChevauxNet> nets = new CollectionSet<>(CourseChevauxNet.class, true, true);
	private final OutputStream out;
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
		final Properties pps = new Properties();
		Pronostic prono = null;
		try {
			Statique.connect();
			pps.put("mail.smtp.from", "Jason.LevifZephyr@gmail.com");
			pps.put("mail.tos", "Francois.Soudant@gmail.com");
			prono = new Pronostic(new FileOutputStream(
					Tools.getDossierParDefaut() + "/Pronostics"
							+ Tools.dateToString(Tools.currentUtilDate(Tools.DATE_FULL), "yyyyMMddHHmm") + ".txt",
					true));
			// prono = new Pronostic(new StringOutputStream());
			prono.init();
		} catch (final Exception e) {
			e.printStackTrace();
		} finally {
			if (prono != null && prono.out instanceof StringOutputStream)
				try {
					ObjetPersistant.getConnexion().mailEnvoi(pps, "Pronostics",
							Tools.stringToHtmlString(prono.out.toString()), "text/html;charset=ISO-8859-1", null);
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
	public Pronostic(final OutputStream out) throws ApplicationException, IOException, InterruptedException,
			KeyManagementException, NoSuchAlgorithmException, KeyStoreException {
		super();
		this.out = out;
		ps = new PrintStream(out, true);
		ps.println("<html><body><font size=\"1\" face=\"Bookman Old Style\">");
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:06:31
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @param typesChevaux
	 * @param ageMin
	 * @param ageMax
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private MultiLayerPerceptron createNet(final Course aCourse) throws IOException, ApplicationException {
		// int chevaux = aCourse.getParticipations().size();
		// chevaux = aCourse.getMaxPartants();
		final DataSet dataSet = new DataSet(aCourse.getInputLen(), 1);
		final int souhait = 5000;
		// final int souhait = 1000;
		/***
		 * jusqu'à tenter d'obtenir souhait courses <br>
		 * on sélectionne les courses ayant le même nbr de participants que la
		 * cible voulue<br>
		 * puis celles ayant n+1 participants et ainsi de suite
		 */
		for (final Course course : aCourse.getCourses(0, souhait)) {
			/**
			 * suppression des courses dont le Cheval et/ou Jockey et/ou
			 * Entraineur manque(nt)
			 */
			for (int i = 0; i < course.getParticipations().size(); i++)
				if (course.getParticipations().get(i).getCheval() == null || //
						course.getParticipations().get(i).getEntraineur() == null
						|| course.getParticipations().get(i).getJockey() == null)
					course.getParticipations().remove(i--);
			/**
			 * pour chaque course création de l'entrée et de la sortie
			 */
			course.createInputOutput(dataSet);
		}
		dataSet.shuffle();
		println(null);
		println("Training Set : " + String.valueOf(dataSet.size()) + " courses");
		final NeuronProperties neuronProperties = new NeuronProperties();
		neuronProperties.setProperty("useBias", true);
		neuronProperties.setProperty("transferFunction", TransferFunctionType.SIGMOID);
		if (false) {
			neuronProperties.setProperty("transferFunction", TransferFunctionType.RAMP);
			neuronProperties.setProperty("transferFunction.slope", 1);
			neuronProperties.setProperty("transferFunction.yHigh", 100);
			neuronProperties.setProperty("transferFunction.yLow", 0);
			neuronProperties.setProperty("transferFunction.xHigh", 100);
			neuronProperties.setProperty("transferFunction.xLow", 0);
		}
		neuronProperties.setProperty("inputFunction", WeightedSum.class);
		final List<Integer> neuronsInLayersVector = new ArrayList<>();
		neuronsInLayersVector.add(Integer.valueOf(aCourse.getInputLen()));
		neuronsInLayersVector.add(Integer.valueOf(aCourse.getInputLen() * 23 / 30));
		neuronsInLayersVector.add(Integer.valueOf(aCourse.getInputLen() * 18 / 30));
		neuronsInLayersVector.add(Integer.valueOf(aCourse.getInputLen() * 10 / 30));
		neuronsInLayersVector.add(Integer.valueOf(aCourse.getInputLen() * 7 / 30));
		neuronsInLayersVector.add(Integer.valueOf(1));
		final MultiLayerPerceptron neuralNet = new MultiLayerPerceptron(neuronsInLayersVector, neuronProperties);
		neuralNet.setLearningRule(new DynamicBackPropagation());
		// neuralNet.setLearningRule(new ResilientPropagation());
		final BackPropagation learningRule = neuralNet.getLearningRule();
		// learningRule.setMinErrorChange(souhait);
		// learningRule.setMinErrorChangeIterationsLimit(souhait);
		learningRule.setLearningRate(0.5);
		learningRule.setMaxError(0.0025);
		// learningRule.setMaxIterations(5000);
		learningRule.setMaxIterations(500);
		/**
		 *
		 */
		// add learning listener in order to print out training info
		lr[0] = -1;
		lr[1] = 0;
		learningRule.addListener(event -> {
			final BackPropagation bp = (BackPropagation) event.getSource();
			if (event.getEventType().equals(LearningEvent.Type.LEARNING_STOPPED)) {
				println(null);
				println("Training completed in " + bp.getCurrentIteration() + " iterations");
				println("With total error " + bp.getTotalNetworkError() + '\n');
			} else if (bp.getCurrentIteration() <= 10) {
				if (bp.getLearningRate() > lr[0])
					lr[0] = bp.getLearningRate();
			}
			// else if (bp.getCurrentIteration() > 10 && bp.getLearningRate() ==
			// lr[0])
			// lr[1]++;
			// if (lr[1] == 20)
			// learningRule.stopLearning();
			else if (bp.getCurrentIteration() % 10 == 0)
				println(String.format("Iteration: %4d | Network error: %-6.6f LearningRate: %-6.6f", //
						bp.getCurrentIteration(), //
						bp.getTotalNetworkError(), //
						bp.getLearningRate() //
				));
		});
		/**
		 *
		 */
		final boolean debug = false;
		if (debug) {
			final DataSet[] ds = dataSet.createTrainingAndTestSubsets(0.7, 0.3);
			neuralNet.learn(ds[0]);
			Evaluation.runFullEvaluation(neuralNet, ds[1]);
			final Evaluation evaluation = new Evaluation();
			// take onlu output column names here
			final String[] labels = new String[1];
			for (int i = 0; i < labels.length; i++)
				labels[i] = "Cheval " + String.valueOf(i);
			evaluation.addEvaluator(new ClassifierEvaluator.MultiClass(labels));
			final EvaluationResult res = evaluation.evaluate(neuralNet, ds[1]);
			print(res);
		} else
			neuralNet.learn(dataSet);
		return neuralNet;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:06:31
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @param typesChevaux
	 * @param ageMin
	 * @param ageMax
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private MultiLayerPerceptron createNet1(final Course aCourse) throws IOException, ApplicationException {
		final int chevaux = aCourse.getParticipations().size();
		final DataSet dataSet = new DataSet(chevaux * aCourse.getInputLen(), chevaux);
		final int souhait = 3000;
		/***
		 * jusqu'à tenter d'obtenir souhait courses <br>
		 * on sélectionne les courses ayant le même nbr de participants que la
		 * cible voulue<br>
		 * puis celles ayant n+1 participants et ainsi de suite
		 */
		for (final Course course : aCourse.getCourses(chevaux, souhait)) {
			/**
			 * suppression des courses dont le Cheval et/ou Jockey et/ou
			 * Entraineur manque(nt)
			 */
			for (int i = 0; i < course.getParticipations().size(); i++)
				if (course.getParticipations().get(i).getCheval() == null || //
						course.getParticipations().get(i).getEntraineur() == null
						|| course.getParticipations().get(i).getJockey() == null)
					course.getParticipations().remove(i--);
			for (int i = 0; i < course.getParticipations().size() && course.getParticipations().size() > chevaux; i++)
				if (course.getParticipations().get(i).getPlace() == null || //
						course.getParticipations().get(i).getPlace().intValue() > chevaux)
					course.getParticipations().remove(i--);
			/**
			 * suppression de x chevaux du moins bien placé au mieux placé pour
			 * que la taille de la collection corresponde à la cible
			 */
			for (int place = chevaux; place >= 0 && course.getParticipations().size() > chevaux; place--)
				for (int i = 0; i < course.getParticipations().size()
						&& course.getParticipations().size() > chevaux; i++)
					if (course.getParticipations().get(i).getPlace().intValue() >= place)
						course.getParticipations().remove(i--);
			/**
			 * pour chaque course création de l'entrée et de la sortie
			 */
			course.createInputOutput(dataSet);
		}
		dataSet.shuffle();
		println(null);
		println("Training Set : " + String.valueOf(dataSet.size()) + " courses");
		final MultiLayerPerceptron neuralNet = new MultiLayerPerceptron(//
				TransferFunctionType.SIGMOID, //
				chevaux * aCourse.getInputLen(), // couche d'entrée
				chevaux * aCourse.getInputLen() * 23 / 30, // 1ère couche cachée
				chevaux * aCourse.getInputLen() * 18 / 30, // 2nd couche cachée
				chevaux * aCourse.getInputLen() * 10 / 30, // 3nd couche cachée
				chevaux * aCourse.getInputLen() * 7 / 30, // 4nd couche cachée
				chevaux// couche de sortie
		);
		neuralNet.setLearningRule(new DynamicBackPropagation());
		// neuralNet.setLearningRule(new ResilientPropagation());
		final BackPropagation learningRule = neuralNet.getLearningRule();
		// learningRule.setMinErrorChange(souhait);
		// learningRule.setMinErrorChangeIterationsLimit(souhait);
		learningRule.setLearningRate(0.5);// 0.5
		learningRule.setMaxError(0.0025);
		learningRule.setMaxIterations(5000);
		learningRule.setMaxIterations(500);
		/**
		 *
		 */
		// add learning listener in order to print out training info
		lr[0] = -1;
		lr[1] = 0;
		learningRule.addListener(event -> {
			final BackPropagation bp = (BackPropagation) event.getSource();
			if (event.getEventType().equals(LearningEvent.Type.LEARNING_STOPPED)) {
				println(null);
				println("Training completed in " + bp.getCurrentIteration() + " iterations");
				println("With total error " + bp.getTotalNetworkError() + '\n');
			} else if (bp.getCurrentIteration() <= 10) {
				if (bp.getLearningRate() > lr[0])
					lr[0] = bp.getLearningRate();
			}
			// else if (bp.getCurrentIteration() > 10 && bp.getLearningRate() ==
			// lr[0])
			// lr[1]++;
			// if (lr[1] == 20)
			// learningRule.stopLearning();
			else if (bp.getCurrentIteration() % 10 == 0)
				println(String.format("Iteration: %4d | Network error: %-6.6f LearningRate: %-6.6f", //
						bp.getCurrentIteration(), //
						bp.getTotalNetworkError(), //
						bp.getLearningRate() //
				));
		});
		/**
		 *
		 */
		final boolean debug = false;
		if (debug) {
			final DataSet[] ds = dataSet.createTrainingAndTestSubsets(0.7, 0.3);
			neuralNet.learn(ds[0]);
			Evaluation.runFullEvaluation(neuralNet, ds[1]);
			final Evaluation evaluation = new Evaluation();
			// take onlu output column names here
			final String[] labels = new String[chevaux];
			for (int i = 0; i < labels.length; i++)
				labels[i] = "Cheval " + String.valueOf(i);
			evaluation.addEvaluator(new ClassifierEvaluator.MultiClass(labels));
			final EvaluationResult res = evaluation.evaluate(neuralNet, ds[1]);
			print(res);
		} else
			neuralNet.learn(dataSet);
		return neuralNet;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 1 mars 2022 17:06:31
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param typeCourse
	 * @param typesChevaux
	 * @param ageMin
	 * @param ageMax
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	private MultiLayerPerceptron createNet2(final Course aCourse) throws IOException, ApplicationException {
		int chevaux = aCourse.getParticipations().size();
		chevaux = aCourse.getMaxPartants();
		final DataSet dataSet = new DataSet(chevaux * aCourse.getInputLen(), chevaux);
		final int souhait = 5000;
		// final int souhait = 1000;
		/***
		 * jusqu'à tenter d'obtenir souhait courses <br>
		 * on sélectionne les courses ayant le même nbr de participants que la
		 * cible voulue<br>
		 * puis celles ayant n+1 participants et ainsi de suite
		 */
		for (final Course course : aCourse.getCourses(chevaux, souhait)) {
			/**
			 * suppression des courses dont le Cheval et/ou Jockey et/ou
			 * Entraineur manque(nt)
			 */
			for (int i = 0; i < course.getParticipations().size(); i++)
				if (course.getParticipations().get(i).getCheval() == null || //
						course.getParticipations().get(i).getEntraineur() == null
						|| course.getParticipations().get(i).getJockey() == null)
					course.getParticipations().remove(i--);
			/**
			 * pour chaque course création de l'entrée et de la sortie
			 */
			course.createInputOutput(dataSet);
		}
		dataSet.shuffle();
		println(null);
		println("Training Set : " + String.valueOf(dataSet.size()) + " courses");
		final MultiLayerPerceptron neuralNet = new MultiLayerPerceptron(//
				TransferFunctionType.SIGMOID, //
				chevaux * aCourse.getInputLen(), // couche d'entrée
				chevaux * aCourse.getInputLen() * 23 / 30, // 1ère couche cachée
				chevaux * aCourse.getInputLen() * 18 / 30, // 2nd couche cachée
				chevaux * aCourse.getInputLen() * 10 / 30, // 3nd couche cachée
				chevaux * aCourse.getInputLen() * 7 / 30, // 4nd couche cachée
				chevaux// couche de sortie
		);
		neuralNet.setLearningRule(new DynamicBackPropagation());
		// neuralNet.setLearningRule(new ResilientPropagation());
		final BackPropagation learningRule = neuralNet.getLearningRule();
		// learningRule.setMinErrorChange(souhait);
		// learningRule.setMinErrorChangeIterationsLimit(souhait);
		learningRule.setLearningRate(0.5);
		learningRule.setMaxError(0.0025);
		// learningRule.setMaxIterations(5000);
		learningRule.setMaxIterations(500);
		/**
		 *
		 */
		// add learning listener in order to print out training info
		lr[0] = -1;
		lr[1] = 0;
		learningRule.addListener(event -> {
			final BackPropagation bp = (BackPropagation) event.getSource();
			if (event.getEventType().equals(LearningEvent.Type.LEARNING_STOPPED)) {
				println(null);
				println("Training completed in " + bp.getCurrentIteration() + " iterations");
				println("With total error " + bp.getTotalNetworkError() + '\n');
			} else if (bp.getCurrentIteration() <= 10) {
				if (bp.getLearningRate() > lr[0])
					lr[0] = bp.getLearningRate();
			}
			// else if (bp.getCurrentIteration() > 10 && bp.getLearningRate() ==
			// lr[0])
			// lr[1]++;
			// if (lr[1] == 20)
			// learningRule.stopLearning();
			else if (bp.getCurrentIteration() % 10 == 0)
				println(String.format("Iteration: %4d | Network error: %-6.6f LearningRate: %-6.6f", //
						bp.getCurrentIteration(), //
						bp.getTotalNetworkError(), //
						bp.getLearningRate() //
				));
		});
		/**
		 *
		 */
		final boolean debug = false;
		if (debug) {
			final DataSet[] ds = dataSet.createTrainingAndTestSubsets(0.7, 0.3);
			neuralNet.learn(ds[0]);
			Evaluation.runFullEvaluation(neuralNet, ds[1]);
			final Evaluation evaluation = new Evaluation();
			// take onlu output column names here
			final String[] labels = new String[chevaux];
			for (int i = 0; i < labels.length; i++)
				labels[i] = "Cheval " + String.valueOf(i);
			evaluation.addEvaluator(new ClassifierEvaluator.MultiClass(labels));
			final EvaluationResult res = evaluation.evaluate(neuralNet, ds[1]);
			print(res);
		} else
			neuralNet.learn(dataSet);
		return neuralNet;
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
	private MultiLayerPerceptron getNet(final Course course) throws IOException, ApplicationException {
		final CourseChevauxNet ccn = nets.get(new CourseChevauxNet(course));
		return ccn == null ? null : ccn.getNet();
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
			java.sql.Date deb;
			deb = Tools.getSqlDate(2024, 11, 14);
			// deb = Tools.currentSqlDate();
			final java.sql.Date fin = new java.sql.Date(deb.getTime() + Tools.JOUR);
			deb = fin;
			// final CanalTurf ct = new CanalTurf();
			// ct.makeArchive(deb);
			// ct.makeArchive(fin);
			final CollectionSet<Course> col = Course.getCourses(deb, deb);
			for (final Course course : col) {
				MultiLayerPerceptron net = getNet(course);
				if (net == null) {
					// final java.util.Date dd =
					// Tools.currentUtilDate(Tools.DATE_FULL);
					// println(Tools.dateToString(dd, "dd/MM/yyyy HH:mm:ss"));
					net = this.createNet(course);
					nets.add(new CourseChevauxNet(course, net));
					// final java.util.Date df =
					// Tools.currentUtilDate(Tools.DATE_FULL);
					// println(Tools.dateToString(df, "dd/MM/yyyy HH:mm:ss"));
					// println(new HeureMinute(df.getTime() - dd.getTime()));
				}
				final DataSet ds = new DataSet(net.getOutputsCount() * course.getInputLen());
				course.createInputOutput(ds);
				final Key[] sortie = new Key[course.getParticipations().size()];
				for (int i = 0; i < sortie.length; i++) {
					net.setInput(ds.get(i).getInput());
					net.calculate();
					final Key k = new Key(i, net.getOutput()[0]);
					sortie[i] = k;
				}
				Arrays.sort(sortie, (k1, k2) -> {
					final double v1 = (double) k1.get(1);
					final double v2 = (double) k2.get(1);
					return v1 == v2 ? 0 : v1 > v2 ? -1 : 1;
				});
				// pronostics
				println(null);
				print(course.toString());
				println("  Network error " + String.valueOf(net.getLearningRule().getTotalNetworkError()));
				for (int place = 1; place <= sortie.length; place++) {
					final Key k = sortie[place - 1];
					final int indice = (int) k.get(0);
					final Participation p = course.getParticipations().get(indice);
					int ix = 0;
					StringBuilder sb;
					if (place == 1) {
						sb = new StringBuilder("place Nom              N°                 Score            ");
						if (Option.CORDE && course.hasCorde())
							sb.append(" Cord");
						if (Option.POIDS && course.hasPoids())
							sb.append(" Poid");
						if (Option.DISTANCE && course.hasDistance())
							sb.append(" Dist");
						if (Option.COTE)
							sb.append(" cote");
						if (Option.AGE)
							sb.append(" age ");
						if (Option.ELO_CHEVAL)
							sb.append(" P Ch");
						if (Option.ELO_ENTRAIN)
							sb.append(" P En");
						if (Option.ELO_JOCKEY)
							sb.append(" P Jo");
						if (Option.GAIN_CHEVAL)
							sb.append(" G Ch");
						if (Option.GAIN_ENTRAIN)
							sb.append(" G En");
						if (Option.GAIN_JOCKEY)
							sb.append(" G Jo");
						println(sb.toString());
					}
					sb = new StringBuilder(String.format(" %2d : %-15.15s (%2d) --> arrivé %2d (%.10f) :  ", //
							place, //
							p.getCheval().toString(), //
							p.getNumero(), //
							p.getPlace() == null ? 0 : p.getPlace(), //
							(double) k.get(1)// score
					));
					if (Option.CORDE && course.hasCorde())
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.POIDS && course.hasPoids())
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.DISTANCE && course.hasDistance())
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.COTE)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.AGE)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.ELO_CHEVAL)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.ELO_ENTRAIN)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.ELO_JOCKEY)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.GAIN_CHEVAL)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.GAIN_ENTRAIN)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					if (Option.GAIN_JOCKEY)
						sb.append(String.format(" %.2f", ds.get(indice).getInput()[ix++]));
					print(sb.toString());
					println(null);
					// break;
				}
			}
		} finally {
			ps.println("</font></body></html>");
			ps.close();
		}
	}

	/**
	 * @throws IOException
	 * @throws ApplicationException
	 * @throws InterruptedException
	 * @throws KeyStoreException
	 * @throws NoSuchAlgorithmException
	 * @throws KeyManagementException
	 */
	private void init2() throws ApplicationException, IOException, InterruptedException, KeyManagementException,
			NoSuchAlgorithmException, KeyStoreException {
		try {
			java.sql.Date deb;
			deb = Tools.getSqlDate(2024, 11, 14);
			// deb = Tools.currentSqlDate();
			final java.sql.Date fin = new java.sql.Date(deb.getTime() + Tools.JOUR);
			deb = fin;
			// final CanalTurf ct = new CanalTurf();
			// ct.makeArchive(deb);
			// ct.makeArchive(fin);
			final CollectionSet<Course> col = Course.getCourses(deb, deb);
			for (final Course course : col) {
				MultiLayerPerceptron net = getNet(course);
				if (net == null) {
					// final java.util.Date dd =
					// Tools.currentUtilDate(Tools.DATE_FULL);
					// println(Tools.dateToString(dd, "dd/MM/yyyy HH:mm:ss"));
					net = this.createNet(course);
					nets.add(new CourseChevauxNet(course, net));
					// final java.util.Date df =
					// Tools.currentUtilDate(Tools.DATE_FULL);
					// println(Tools.dateToString(df, "dd/MM/yyyy HH:mm:ss"));
					// println(new HeureMinute(df.getTime() - dd.getTime()));
				}
				final DataSet ds = new DataSet(net.getOutputsCount() * course.getInputLen());
				course.createInputOutput(ds);
				net.setInput(ds.get(0).getInput());
				net.calculate();
				// pronostics
				println(null);
				print(course.toString());
				println("  Network error " + String.valueOf(net.getLearningRule().getTotalNetworkError()));
				final double[] out = net.getOutput();
				final double[] sorted_out = Arrays.copyOf(out, out.length);
				Arrays.sort(sorted_out);
				final int max = out.length; // out.length < 6 ? out.length : 6;
				for (int place = 1; place <= max; place++)
					for (int idx = 0; idx < course.getParticipations().size(); idx++)
						if (out[idx] == sorted_out[sorted_out.length - place]) {
							final Participation p = course.getParticipations().get(idx);
							int ix = idx * course.getInputLen();
							StringBuilder sb;
							if (place == 1) {
								sb = new StringBuilder("place Nom              N°                 Score            ");
								if (course.hasCorde())
									sb.append(" Cord");
								if (course.hasPoids())
									sb.append(" Poid");
								if (course.hasDistance())
									sb.append(" Dist");
								// sb.append(" cote ");
								sb.append("  Age   ");
								sb.append("P Ch  P En  P Jo  G Ch  G En  G Jo");
								println(sb.toString());
							}
							sb = new StringBuilder(String.format(" %2d : %-15.15s (%2d) --> arrivé %2d (%.10f) :  ", //
									place, //
									p.getCheval().toString(), //
									p.getNumero(), //
									p.getPlace() == null ? 0 : p.getPlace(), //
									out[idx] // score
							));
							if (course.hasCorde())
								sb.append(String.format(" %.2f", net.getInputNeurons().get(ix++).getNetInput()));
							if (course.hasPoids())
								sb.append(String.format(" %.2f", net.getInputNeurons().get(ix++).getNetInput()));
							if (course.hasDistance())
								sb.append(String.format(" %.2f", net.getInputNeurons().get(ix++).getNetInput()));
							// sb.append(String.format(" %.2f",
							// net.getInputNeurons().get(ix++).getNetInput()));//
							// cote
							sb.append(String.format("  %.2f", net.getInputNeurons().get(ix++).getNetInput()));// age
							sb.append(String.format("  %.2f  %.2f  %.2f  %.2f  %.2f  %.2f",
									net.getInputNeurons().get(ix++).getNetInput(), // prob
									net.getInputNeurons().get(ix++).getNetInput(), // prob
									net.getInputNeurons().get(ix++).getNetInput(), // prob
									net.getInputNeurons().get(ix++).getNetInput(), // gain
									net.getInputNeurons().get(ix++).getNetInput(), // gain
									net.getInputNeurons().get(ix++).getNetInput() // gain
							));
							print(sb.toString());
							println(null);
							break;
						}
			}
		} finally {
			ps.println("</font></body></html>");
			ps.close();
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
		ps.flush();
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
