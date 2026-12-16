package com.fsoudant.turf.other;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class HorseRaceNN {
	// =========================================================
	// 1. Données : une course = N partants + un contexte + un gagnant
	// =========================================================
	public static class Model {
		final Dense[] layers;

		public static double[] softmax(final double[] s) {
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

		public Model(final int inputSize, final int hidden1, final int hidden2, final Random rng) {
			this.layers = new Dense[] { new Dense(inputSize, hidden1, true, rng),
					new Dense(hidden1, hidden2, true, rng), new Dense(hidden2, 1, false, rng) };
		}

		// Prédiction : probas de gagner pour chaque partant
		public double[] predict(final Race race) {
			final int n = race.nRunners();
			final double[] scores = new double[n];
			for (int i = 0; i < n; i++)
				scores[i] = score(race.inputFor(i));
			return softmax(scores);
		}

		public double score(final double[] x) {
			double[] h = x;
			for (final Dense l : layers)
				h = l.forward(h);
			return h[0];
		}

		// Entraînement sur un mini-batch de courses
		public double trainBatch(final List<Race> batch, final double lr) {
			double totalLoss = 0.0;
			for (final Race race : batch) {
				final int n = race.nRunners();
				// ---- Forward ----
				final double[][] inputs = new double[n][];
				final double[] scores = new double[n];
				for (int i = 0; i < n; i++) {
					inputs[i] = race.inputFor(i);
					scores[i] = score(inputs[i]);
				}
				final double[] probs = softmax(scores);
				totalLoss += -Math.log(Math.max(probs[race.winnerIdx], 1e-12));
				// ---- Backward ----
				// dL/ds_i = p_i - y_i
				for (int i = 0; i < n; i++) {
					final double gradScore = probs[i] - (i == race.winnerIdx ? 1.0 : 0.0);
					if (gradScore == 0.0)
						continue;
					// On refait un forward pour restaurer les caches de CE
					// cheval
					// (ils ont été écrasés par le dernier forward).
					score(inputs[i]);
					double[] g = new double[] { gradScore };
					for (int l = layers.length - 1; l >= 0; l--)
						g = layers[l].backward(g);
				}
			}
			// ---- Mise à jour des paramètres ----
			for (final Dense l : layers)
				l.step(lr, batch.size());
			for (final Dense l : layers)
				l.zeroGrad();
			return totalLoss / batch.size();
		}
	}
	// =========================================================
	// 2. Couche dense (entièrement connectée) avec cache pour backprop
	// =========================================================

	public static class Race {
		public final double[] context; // [nFeaturesCourse]
		public final double[][] runnerFeatures; // [nPartants][nFeaturesCheval]
		public final int winnerIdx;

		public Race(final double[][] runnerFeatures, final double[] context, final int winnerIdx) {
			this.runnerFeatures = runnerFeatures;
			this.context = context;
			this.winnerIdx = winnerIdx;
		}

		// Concatène [featuresCheval | featuresCourse] pour le cheval i
		public double[] inputFor(final int i) {
			final double[] r = runnerFeatures[i];
			final double[] x = new double[r.length + context.length];
			System.arraycopy(r, 0, x, 0, r.length);
			System.arraycopy(context, 0, x, r.length, context.length);
			return x;
		}

		public int nRunners() {
			return runnerFeatures.length;
		}
	}
	// =========================================================
	// 3. Modèle "conditional softmax"
	// - encodeur partagé f_theta(x_i, c) -> score
	// - softmax sur les partants
	// - perte = -log P(gagnant réel)
	// =========================================================

	static class Dense {
		final double[] b; // [out]
		// cache du dernier forward (utilisé par backward)
		double[] cachedInput;
		double[] cachedPre;
		final double[] gb;
		final double[][] gW; // gradients accumulés
		final int inSize, outSize;
		final boolean relu;
		final double[][] W; // [out][in]

		Dense(final int inSize, final int outSize, final boolean relu, final Random rng) {
			this.inSize = inSize;
			this.outSize = outSize;
			this.relu = relu;
			this.W = new double[outSize][inSize];
			this.b = new double[outSize];
			this.gW = new double[outSize][inSize];
			this.gb = new double[outSize];
			// init He (adapté à ReLU)
			final double scale = Math.sqrt(2.0 / inSize);
			for (int i = 0; i < outSize; i++)
				for (int j = 0; j < inSize; j++)
					W[i][j] = rng.nextGaussian() * scale;
		}

		// gradPre = dL/d(preActivation). Retourne dL/d(input).
		// Accumule gW et gb (seront appliqués en fin de batch).
		double[] backward(final double[] gradPre) {
			final double[] gradIn = new double[inSize];
			for (int i = 0; i < outSize; i++) {
				double g = gradPre[i];
				if (relu && cachedPre[i] <= 0.0)
					g = 0.0; // dérivée ReLU
				for (int j = 0; j < inSize; j++) {
					gW[i][j] += g * cachedInput[j];
					gradIn[j] += g * W[i][j];
				}
				gb[i] += g;
			}
			return gradIn;
		}

		double[] forward(final double[] x) {
			cachedInput = x;
			cachedPre = new double[outSize];
			final double[] out = new double[outSize];
			for (int i = 0; i < outSize; i++) {
				double s = b[i];
				for (int j = 0; j < inSize; j++)
					s += W[i][j] * x[j];
				cachedPre[i] = s;
				out[i] = relu ? Math.max(0.0, s) : s;
			}
			return out;
		}

		void step(final double lr, final int batchSize) {
			for (int i = 0; i < outSize; i++) {
				for (int j = 0; j < inSize; j++)
					W[i][j] -= lr * gW[i][j] / batchSize;
				b[i] -= lr * gb[i] / batchSize;
			}
		}

		void zeroGrad() {
			for (final double[] row : gW)
				Arrays.fill(row, 0.0);
			Arrays.fill(gb, 0.0);
		}
	}
	// =========================================================
	// 4. Évaluation
	// =========================================================

	public static void main(final String[] args) {
		final Random rng = new Random(42);
		final int nRunnerFeat = 10; // nb de features par cheval
		final int nCtxFeat = 5; // nb de features de course
		final Model model = new Model(nRunnerFeat + nCtxFeat, 64, 32, rng);
		final List<Race> races = generateSyntheticRaces(3000, nRunnerFeat, nCtxFeat, rng);
		// Split TEMPOREL (dans la vraie vie : trier par date, PAS de shuffle
		// global)
		final int split = (int) (races.size() * 0.8);
		final List<Race> train = races.subList(0, split);
		final List<Race> test = races.subList(split, races.size());
		final int batchSize = 32;
		final double lr = 0.01;
		final int epochs = 15;
		for (int epoch = 1; epoch <= epochs; epoch++) {
			// En pratique avec un vrai dataset : ne pas mélanger entre dates !
			Collections.shuffle(train, rng);
			double trainLoss = 0.0;
			int nb = 0;
			for (int i = 0; i < train.size(); i += batchSize) {
				final List<Race> batch = train.subList(i, Math.min(i + batchSize, train.size()));
				trainLoss += model.trainBatch(batch, lr);
				nb++;
			}
			final double testLoss = evaluate(model, test);
			System.out.printf("Epoch %2d | train %.4f | test %.4f%n", epoch, trainLoss / nb, testLoss);
		}
		// Exemple de prédiction
		final Race r = test.get(0);
		final double[] p = model.predict(r);
		System.out.println("\nProbabilités par partant : " + Arrays.toString(p));
		System.out.println("Somme = " + Arrays.stream(p).sum()); // ~1.0
		System.out.println("Gagnant réel (index) : " + r.winnerIdx);
	}
	// =========================================================
	// 5. Exemple : données synthétiques + boucle d'entraînement
	// =========================================================

	static double evaluate(final Model model, final List<Race> races) {
		double loss = 0.0;
		for (final Race r : races) {
			final double[] p = model.predict(r);
			loss += -Math.log(Math.max(p[r.winnerIdx], 1e-12));
		}
		return loss / races.size();
	}

	// Génère des courses synthétiques où la "vraie" force dépend
	// non linéairement des features, pour vérifier que le réseau apprend.
	static List<Race> generateSyntheticRaces(final int n, final int nRF, final int nCF, final Random rng) {
		final List<Race> races = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			final int nRunners = 5 + rng.nextInt(15); // 5 à 19 partants
			final double[] ctx = new double[nCF];
			for (int j = 0; j < nCF; j++)
				ctx[j] = rng.nextGaussian();
			final double[][] rf = new double[nRunners][nRF];
			final double[] latent = new double[nRunners];
			for (int i = 0; i < nRunners; i++) {
				for (int j = 0; j < nRF; j++)
					rf[i][j] = rng.nextGaussian();
				latent[i] = 0.5 * rf[i][0] - 0.3 * rf[i][1] + 0.2 * rf[i][2] * ctx[0] + 0.15 * rf[i][3] * rf[i][4]
						+ rng.nextGaussian() * 0.5;
			}
			final double[] p = Model.softmax(latent);
			final double u = rng.nextDouble();
			double cum = 0.0;
			int winner = 0;
			for (int i = 0; i < nRunners; i++) {
				cum += p[i];
				if (u <= cum) {
					winner = i;
					break;
				}
			}
			races.add(new Race(rf, ctx, winner));
		}
		return races;
	}
}
