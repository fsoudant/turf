package com.fsoudant.turf.other;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class HorseRaceNNv2 {
	// ============================================================
	// Dense avec cache explicite (un cache par appel)
	// ============================================================
	static class Dense {
		static class Cache {
			double[] input;
			double[] pre;
		}

		final double[] b;
		final double[] gb;
		final double[][] gW;
		final int inSize, outSize;
		final boolean relu;
		final double[][] W;

		Dense(final int inSize, final int outSize, final boolean relu, final Random rng) {
			this.inSize = inSize;
			this.outSize = outSize;
			this.relu = relu;
			this.W = new double[outSize][inSize];
			this.b = new double[outSize];
			this.gW = new double[outSize][inSize];
			this.gb = new double[outSize];
			final double scale = Math.sqrt(2.0 / inSize); // init He
			for (int i = 0; i < outSize; i++)
				for (int j = 0; j < inSize; j++)
					W[i][j] = rng.nextGaussian() * scale;
		}

		double[] backward(final Cache cache, final double[] gradPre) {
			final double[] gradIn = new double[inSize];
			for (int i = 0; i < outSize; i++) {
				double g = gradPre[i];
				if (relu && cache.pre[i] <= 0.0)
					g = 0.0;
				for (int j = 0; j < inSize; j++) {
					gW[i][j] += g * cache.input[j];
					gradIn[j] += g * W[i][j];
				}
				gb[i] += g;
			}
			return gradIn;
		}

		double[] forward(final double[] x, final Cache cache) {
			cache.input = x;
			cache.pre = new double[outSize];
			final double[] out = new double[outSize];
			for (int i = 0; i < outSize; i++) {
				double s = b[i];
				for (int j = 0; j < inSize; j++)
					s += W[i][j] * x[j];
				cache.pre[i] = s;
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

	// ============================================================
	// Embedding : table [nCategories][dim]
	// forward = lookup, backward = accumulation sur la ligne
	// ============================================================
	static class Embedding {
		final double[][] grad;
		int lastIdx;
		final int nCat, dim;
		final double[][] table;

		Embedding(final int nCat, final int dim, final Random rng) {
			this.nCat = nCat;
			this.dim = dim;
			this.table = new double[nCat][dim];
			this.grad = new double[nCat][dim];
			for (final double[] row : table)
				for (int i = 0; i < dim; i++)
					row[i] = rng.nextGaussian() * 0.1;
		}

		void backward(final double[] gradOut) {
			final double[] g = grad[lastIdx];
			for (int i = 0; i < dim; i++)
				g[i] += gradOut[i];
		}

		double[] forward(final int idx) {
			lastIdx = idx;
			return table[idx];
		}

		void step(final double lr, final int batchSize) {
			for (int c = 0; c < nCat; c++)
				for (int i = 0; i < dim; i++)
					table[c][i] -= lr * grad[c][i] / batchSize;
		}

		void zeroGrad() {
			for (final double[] row : grad)
				Arrays.fill(row, 0.0);
		}
	}

	// ============================================================
	// Modèle multi-tâches :
	// encodeur partagé -> h_i
	// tête "gagnant" -> softmax sur la course
	// tête "top 3" -> sigmoïde par cheval
	// ============================================================
	static class Model {
		final int embDim;
		final Dense[] encoder;
		final Dense headWinner, headTop3;
		final Embedding jockeyEmb, trainerEmb, hippoEmb;
		final double lambda = 0.5; // poids de la perte top-3

		Model(final int jockeyVocab, final int trainerVocab, final int hippoVocab, final int embDim,
				final int nRunnerNum, final int nCtxNum, final int hidden, final Random rng) {
			this.embDim = embDim;
			this.jockeyEmb = new Embedding(jockeyVocab, embDim, rng);
			this.trainerEmb = new Embedding(trainerVocab, embDim, rng);
			this.hippoEmb = new Embedding(hippoVocab, embDim, rng);
			final int inputSize = nRunnerNum + 3 * embDim + nCtxNum;
			this.encoder = new Dense[] { new Dense(inputSize, hidden, true, rng),
					new Dense(hidden, hidden, true, rng) };
			this.headWinner = new Dense(hidden, 1, false, rng);
			this.headTop3 = new Dense(hidden, 1, false, rng);
		}

		// Construit le vecteur d'entrée d'un cheval i :
		// [num_i | emb_jockey | emb_trainer | ctx_course | emb_hippodrome]
		public double[][] predict(final Race race) {
			final int n = race.nRunners();
			final double[] scoresW = new double[n];
			final double[] probsT = new double[n];
			final Dense.Cache dummy = new Dense.Cache();
			for (int i = 0; i < n; i++) {
				final double[] x = buildInput(race, i);
				double[] h = x;
				for (final Dense l : encoder)
					h = l.forward(h, dummy);
				scoresW[i] = headWinner.forward(h, dummy)[0];
				probsT[i] = sigmoid(headTop3.forward(h, dummy)[0]);
			}
			return new double[][] { softmax(scoresW), probsT };
		}

		// ---- Prédiction pure (pas de cache, pas de gradient) ----
		// Retourne double[2][n] : [0] = P(gagnant), [1] = P(top 3)
		public double trainBatch(final List<Race> batch, final double lr) {
			double totalLoss = 0.0;
			for (final Race r : batch)
				totalLoss += trainRace(r);
			stepAll(lr, batch.size());
			zeroGradAll();
			return totalLoss / batch.size();
		}

		// ---- Un pas d'entraînement sur un mini-batch ----
		private double[] buildInput(final Race race, final int i) {
			final Runner r = race.runners.get(i);
			final double[] jockVec = jockeyEmb.table[r.jockeyId];
			final double[] trainVec = trainerEmb.table[r.trainerId];
			final double[] hippoVec = hippoEmb.table[race.hippodromeId];
			final int d = r.numeric.length + 3 * embDim + race.ctxNumeric.length;
			final double[] x = new double[d];
			int k = 0;
			for (final double v : r.numeric)
				x[k++] = v;
			for (final double v : jockVec)
				x[k++] = v;
			for (final double v : trainVec)
				x[k++] = v;
			for (final double v : race.ctxNumeric)
				x[k++] = v;
			for (final double v : hippoVec)
				x[k++] = v;
			return x;
		}

		private void stepAll(final double lr, final int batchSize) {
			for (final Dense l : encoder)
				l.step(lr, batchSize);
			headWinner.step(lr, batchSize);
			headTop3.step(lr, batchSize);
			jockeyEmb.step(lr, batchSize);
			trainerEmb.step(lr, batchSize);
			hippoEmb.step(lr, batchSize);
		}

		private double trainRace(final Race race) {
			final int n = race.nRunners();
			final int nNum = race.runners.get(0).numeric.length;
			final int nCtx = race.ctxNumeric.length;
			final double[][] inputs = new double[n][];
			final Dense.Cache[][] encCaches = new Dense.Cache[n][];
			final double[][] hidden = new double[n][];
			final Dense.Cache[] cW = new Dense.Cache[n];
			final Dense.Cache[] cT = new Dense.Cache[n];
			final double[] scoreW = new double[n];
			final double[] scoreT = new double[n];
			// ---------- Forward ----------
			for (int i = 0; i < n; i++) {
				final double[] x = buildInput(race, i);
				inputs[i] = x;
				encCaches[i] = new Dense.Cache[encoder.length];
				double[] h = x;
				for (int l = 0; l < encoder.length; l++) {
					encCaches[i][l] = new Dense.Cache();
					h = encoder[l].forward(h, encCaches[i][l]);
				}
				hidden[i] = h;
				cW[i] = new Dense.Cache();
				cT[i] = new Dense.Cache();
				scoreW[i] = headWinner.forward(h, cW[i])[0];
				scoreT[i] = headTop3.forward(h, cT[i])[0];
			}
			// Tête gagnant : softmax + CE
			final double[] probsW = softmax(scoreW);
			final double lossW = -Math.log(Math.max(probsW[race.winnerIdx], 1e-12));
			// Tête top3 : sigmoïde + BCE moyenne
			final double[] probsT = new double[n];
			double lossT = 0.0;
			for (int i = 0; i < n; i++) {
				probsT[i] = sigmoid(scoreT[i]);
				final double y = race.isTop3[i] ? 1.0 : 0.0;
				lossT += -(y * Math.log(Math.max(probsT[i], 1e-12))
						+ (1 - y) * Math.log(Math.max(1 - probsT[i], 1e-12)));
			}
			lossT /= n;
			// ---------- Backward ----------
			final double[] hippoGradLocal = new double[embDim];
			for (int i = 0; i < n; i++) {
				// dL/dscore
				final double gW_scalar = probsW[i] - (i == race.winnerIdx ? 1.0 : 0.0);
				final double y = race.isTop3[i] ? 1.0 : 0.0;
				final double gT_scalar = (probsT[i] - y) * lambda / n;
				final double[] g1 = headWinner.backward(cW[i], new double[] { gW_scalar });
				final double[] g2 = headTop3.backward(cT[i], new double[] { gT_scalar });
				double[] gradH = new double[hidden[i].length];
				for (int j = 0; j < gradH.length; j++)
					gradH[j] = g1[j] + g2[j];
				// Rétroprop jusqu'à l'entrée du cheval
				for (int l = encoder.length - 1; l >= 0; l--)
					gradH = encoder[l].backward(encCaches[i][l], gradH);
				// gradH = dL/d(input_i). Découpage :
				// [0, nNum) -> numeric (ignoré)
				// [nNum, nNum+embDim) -> jockey
				// [+embDim, +2*embDim) -> trainer
				// [+2*embDim, +2*embDim+nCtx) -> ctx (ignoré)
				// [+2*embDim+nCtx, +3*embDim+nCtx) -> hippodrome
				int off = nNum;
				final double[] gJock = Arrays.copyOfRange(gradH, off, off + embDim);
				off += embDim;
				final double[] gTrain = Arrays.copyOfRange(gradH, off, off + embDim);
				off += embDim;
				off += nCtx;
				final double[] gHippo = Arrays.copyOfRange(gradH, off, off + embDim);
				final Runner r = race.runners.get(i);
				jockeyEmb.lastIdx = r.jockeyId;
				jockeyEmb.backward(gJock);
				trainerEmb.lastIdx = r.trainerId;
				trainerEmb.backward(gTrain);
				for (int j = 0; j < embDim; j++)
					hippoGradLocal[j] += gHippo[j];
			}
			// Le hippodrome est partagé par tous les partants : on accumule une
			// fois.
			hippoEmb.lastIdx = race.hippodromeId;
			hippoEmb.backward(hippoGradLocal);
			return lossW + lambda * lossT;
		}

		private void zeroGradAll() {
			for (final Dense l : encoder)
				l.zeroGrad();
			headWinner.zeroGrad();
			headTop3.zeroGrad();
			jockeyEmb.zeroGrad();
			trainerEmb.zeroGrad();
			hippoEmb.zeroGrad();
		}
	}

	static class Race {
		double[] ctxNumeric;
		int hippodromeId; // distance, allocation, terrain...
		boolean[] isTop3;
		List<Runner> runners;
		int winnerIdx;

		int nRunners() {
			return runners.size();
		}
	}

	// ============================================================
	// Données
	// ============================================================
	static class Runner {
		int jockeyId; // Elo, gains, âge, corde, poids, fers...
		double[] numeric;
		int trainerId;

		Runner(final double[] n, final int j, final int t) {
			numeric = n;
			jockeyId = j;
			trainerId = t;
		}
	}

	// ============================================================
	// Démo
	// ============================================================
	public static void main(final String[] args) {
		final Random rng = new Random(42);
		final int nRunnerNum = 8;
		final int nCtxNum = 4;
		final int embDim = 8;
		final int jockeyVocab = 200, trainerVocab = 150, hippoVocab = 30;
		final Model model = new Model(jockeyVocab, trainerVocab, hippoVocab, embDim, nRunnerNum, nCtxNum, 64, rng);
		final List<Race> data = generateSynthetic(3000, nRunnerNum, nCtxNum, jockeyVocab, trainerVocab, hippoVocab,
				rng);
		// Split TEMPOREL dans la vraie vie. Ici données synthétiques -> ordre
		// aléatoire.
		final int split = (int) (data.size() * 0.8);
		final List<Race> train = data.subList(0, split);
		final List<Race> test = data.subList(split, data.size());
		final int batchSize = 32;
		final double lr = 0.01;
		for (int epoch = 1; epoch <= 10; epoch++) {
			Collections.shuffle(train, rng);
			double trLoss = 0.0;
			int nb = 0;
			for (int i = 0; i < train.size(); i += batchSize) {
				final List<Race> batch = train.subList(i, Math.min(i + batchSize, train.size()));
				trLoss += model.trainBatch(batch, lr);
				nb++;
			}
			// Éval : log-loss sur le gagnant + exactitude top1 / top3
			double teLoss = 0.0;
			int hit1 = 0, hit3 = 0;
			for (final Race r : test) {
				final double[] pw = model.predict(r)[0];
				teLoss += -Math.log(Math.max(pw[r.winnerIdx], 1e-12));
				int argmax = 0;
				for (int i = 1; i < pw.length; i++)
					if (pw[i] > pw[argmax])
						argmax = i;
				if (argmax == r.winnerIdx)
					hit1++;
				final Integer[] order = new Integer[pw.length];
				for (int i = 0; i < pw.length; i++)
					order[i] = i;
				Arrays.sort(order, (a, b) -> Double.compare(pw[b], pw[a]));
				for (int k = 0; k < Math.min(3, pw.length); k++)
					if (order[k] == r.winnerIdx) {
						hit3++;
						break;
					}
			}
			teLoss /= test.size();
			System.out.printf("Epoch %2d | train %.4f | test-logLoss %.4f | top1 %.3f | top3 %.3f%n", epoch,
					trLoss / nb, teLoss, (double) hit1 / test.size(), (double) hit3 / test.size());
		}
		final Race r = test.get(0);
		final double[][] pred = model.predict(r);
		System.out.println("\nProba gagnant : " + Arrays.toString(pred[0]));
		System.out.println("Proba top3    : " + Arrays.toString(pred[1]));
		System.out.println("Gagnant réel  : " + r.winnerIdx);
	}

	// ---- Données synthétiques avec talents cachés par jockey / entraîneur
	// ----
	static List<Race> generateSynthetic(final int n, final int nRF, final int nCF, final int nj, final int nt,
			final int nh, final Random rng) {
		final List<Race> races = new ArrayList<>();
		final double[] jockeySkill = new double[nj];
		final double[] trainerSkill = new double[nt];
		for (int i = 0; i < nj; i++)
			jockeySkill[i] = rng.nextGaussian();
		for (int i = 0; i < nt; i++)
			trainerSkill[i] = rng.nextGaussian();
		for (int k = 0; k < n; k++) {
			final int nRun = 5 + rng.nextInt(15);
			final double[] ctx = new double[nCF];
			for (int j = 0; j < nCF; j++)
				ctx[j] = rng.nextGaussian();
			final int hippo = rng.nextInt(nh);
			final List<Runner> runners = new ArrayList<>();
			final double[] latent = new double[nRun];
			for (int i = 0; i < nRun; i++) {
				final double[] feat = new double[nRF];
				for (int j = 0; j < nRF; j++)
					feat[j] = rng.nextGaussian();
				final int jid = rng.nextInt(nj);
				final int tid = rng.nextInt(nt);
				runners.add(new Runner(feat, jid, tid));
				// La "vraie" force dépend des features, des embeddings et du
				// contexte.
				latent[i] = 0.6 * feat[0] - 0.3 * feat[1] + 0.4 * jockeySkill[jid] + 0.3 * trainerSkill[tid]
						+ 0.2 * feat[2] * ctx[0] + rng.nextGaussian() * 0.5;
			}
			final double[] p = softmax(latent);
			final double u = rng.nextDouble();
			double cum = 0.0;
			int winner = 0;
			for (int i = 0; i < nRun; i++) {
				cum += p[i];
				if (u <= cum) {
					winner = i;
					break;
				}
			}
			final Integer[] order = new Integer[nRun];
			for (int i = 0; i < nRun; i++)
				order[i] = i;
			Arrays.sort(order, (a, b) -> Double.compare(latent[b], latent[a]));
			final boolean[] top3 = new boolean[nRun];
			for (int i = 0; i < Math.min(3, nRun); i++)
				top3[order[i]] = true;
			final Race race = new Race();
			race.runners = runners;
			race.ctxNumeric = ctx;
			race.hippodromeId = hippo;
			race.winnerIdx = winner;
			race.isTop3 = top3;
			races.add(race);
		}
		return races;
	}

	// ============================================================
	// Fonctions
	// ============================================================
	static double sigmoid(final double x) {
		return 1.0 / (1.0 + Math.exp(-x));
	}

	static double[] softmax(final double[] s) {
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
}
