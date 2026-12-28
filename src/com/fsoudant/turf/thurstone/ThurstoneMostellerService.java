package com.fsoudant.turf.thurstone;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SplittableRandom;

import com.fsoudant.turf.Participation;

public class ThurstoneMostellerService {
	// ThurstoneMostellerService tmService = new ThurstoneMostellerService();
	// long raceIndex = 0L;
	// for (List<Participation> raceParticipations :
	// coursesTrieesChronologiquement) {
	// tmService.processRace(raceParticipations, ++raceIndex);
	// }
	public enum Role {
		CHEVAL, ENTRAINEUR, JOCKEY,
	}

	private record EntityKey(Role role, String discipline, Object entityId) {
	}

	private static final class RatingState {
		double lastDay;
		double mu;
		double sigma2;

		RatingState(final double mu, final double sigma2, final double lastDay) {
			this.mu = mu;
			this.sigma2 = sigma2;
			this.lastDay = lastDay;
		}
	}

	private static final double INV_SQRT_2 = 1.0 / Math.sqrt(2.0);
	private static final double INV_SQRT_2PI = 1.0 / Math.sqrt(2.0 * Math.PI);
	private final double beta2;
	private final double conservativeK;
	private final double kappa;
	private final int mcSamples;
	private final double mu0;
	private final Map<Role, Double> sigma0ByRole;
	private final Map<EntityKey, RatingState> states = new HashMap<>(524_288);
	private final Map<Role, Double> tau2PerDayByRole;

	private static double erf(final double z) {
		final double t = 1.0 / (1.0 + 0.5 * Math.abs(z));
		final double ans = 1.0 - t * Math
				.exp(-z * z - 1.26551223 + t * (1.00002368 + t * (0.37409196 + t * (0.09678418 + t * (-0.18628806 + t
						* (0.27886807 + t * (-1.13520398 + t * (1.48851587 + t * (-0.82215223 + t * 0.17087277)))))))));
		return z >= 0.0 ? ans : -ans;
	}

	// Approximation d'Abramowitz & Stegun 7.1.26 (erreur < 1.5e-7)
	private static double normCdf(final double x) {
		return 0.5 * (1.0 + erf(x * INV_SQRT_2));
	}

	private static Double nullableMean(final List<Double> values) {
		double sum = 0.0;
		int count = 0;
		for (final Double v : values)
			if (v != null && Double.isFinite(v)) {
				sum += v;
				count++;
			}
		return count == 0 ? null : sum / count;
	}

	private static Double nullableMin(final List<Double> values) {
		double min = Double.POSITIVE_INFINITY;
		int count = 0;
		for (final Double v : values)
			if (v != null && Double.isFinite(v)) {
				if (v < min)
					min = v;
				count++;
			}
		return count == 0 ? null : min;
	}
	// --- Points d'adaptation à vos entités Cheval / Jockey / Entraineur /
	// Course ---

	private static double probitV(final double t) {
		if (t < -10.0)
			return -t;
		final double pdf = INV_SQRT_2PI * Math.exp(-0.5 * t * t);
		final double cdf = Math.max(normCdf(t), 1e-300);
		return pdf / cdf;
	}

	private static double probitW(final double t, final double v) {
		final double w = v * (v + t);
		return Math.max(0.0, Math.min(1.0, w));
	}

	private static double sq(final double x) {
		return x * x;
	}

	public ThurstoneMostellerService() {
		this(25.0, Map.of(Role.CHEVAL, 8.33, Role.JOCKEY, 5.0, Role.ENTRAINEUR, 4.0), 4.16,
				Map.of(Role.CHEVAL, 0.08, Role.JOCKEY, 0.02, Role.ENTRAINEUR, 0.015), 1e-4, 3.0, 1000);
	}

	public ThurstoneMostellerService(final double mu0, final Map<Role, Double> sigma0ByRole, final double betaPerf,
			final Map<Role, Double> tauPerDayByRole, final double kappa, final double conservativeK,
			final int mcSamples) {
		this.mu0 = mu0;
		this.sigma0ByRole = sigma0ByRole;
		this.beta2 = betaPerf * betaPerf;
		this.tau2PerDayByRole = Map.of(Role.CHEVAL, sq(tauPerDayByRole.get(Role.CHEVAL)), Role.JOCKEY,
				sq(tauPerDayByRole.get(Role.JOCKEY)), Role.ENTRAINEUR, sq(tauPerDayByRole.get(Role.ENTRAINEUR)));
		this.kappa = kappa;
		this.conservativeK = conservativeK;
		this.mcSamples = mcSamples;
	}

	/**
	 * Traite une course dans l'ordre chronologique strict : 1) Renseigne les
	 * attributs pré-course (sans fuite de données) + écarts intra-course 2) Met
	 * à jour les états Thurstone-Mosteller après la course (synchrone)
	 */
	public void processRace(final List<Participation> rawParticipations, final long raceSeed) {
		final List<Participation> runners = rawParticipations.stream().filter(p -> !isNonRunner(p)).toList();
		final int n = runners.size();
		if (n == 0)
			return;
		final String disc = disciplineKey(runners.get(0));
		final double day = raceDay(runners.get(0));
		final RatingState[] cStates = new RatingState[n];
		final RatingState[] jStates = new RatingState[n];
		final RatingState[] tStates = new RatingState[n];
		final double[] muC = new double[n];
		final double[] muJ = new double[n];
		final double[] muT = new double[n];
		final double[] s2C = new double[n];
		final double[] s2J = new double[n];
		final double[] s2T = new double[n];
		final double[] muTotal = new double[n];
		final double[] s2Ent = new double[n];
		final double[] s2Total = new double[n];
		final double[] sigmaTotal = new double[n];
		for (int i = 0; i < n; i++) {
			final Participation p = runners.get(i);
			cStates[i] = getAndDrift(Role.CHEVAL, disc, entityId(p.getCheval()), day);
			jStates[i] = getAndDrift(Role.JOCKEY, disc, entityId(p.getJockey()), day);
			tStates[i] = getAndDrift(Role.ENTRAINEUR, disc, entityId(p.getEntraineur()), day);
			muC[i] = cStates[i].mu;
			muJ[i] = jStates[i].mu;
			muT[i] = tStates[i].mu;
			s2C[i] = cStates[i].sigma2;
			s2J[i] = jStates[i].sigma2;
			s2T[i] = tStates[i].sigma2;
			muTotal[i] = muC[i] + muJ[i] + muT[i];
			s2Ent[i] = s2C[i] + s2J[i] + s2T[i];
			s2Total[i] = s2Ent[i] + beta2;
			sigmaTotal[i] = Math.sqrt(s2Total[i]);
			// Snapshot pré-course
			p.setTmMuPrecedentCheval(muC[i]);
			p.setTmSigmaPrecedentCheval(Math.sqrt(s2C[i]));
			p.setTmMuPrecedentJockey(muJ[i]);
			p.setTmSigmaPrecedentJockey(Math.sqrt(s2J[i]));
			p.setTmMuPrecedentEntraineur(muT[i]);
			p.setTmSigmaPrecedentEntraineur(Math.sqrt(s2T[i]));
			p.setTmMuTotal(muTotal[i]);
			p.setTmSigmaTotal(sigmaTotal[i]);
			p.setTmConservative(muTotal[i] - conservativeK * sigmaTotal[i]);
		}
		// Features relatives intra-course + probabilités pré-course
		populateIntraRaceFeatures(runners, muTotal, sigmaTotal, raceSeed);
		if (n < 2)
			return;
		// Mise à jour Thurstone-Mosteller (Weng-Lin par paires)
		final int[] ranks = new int[n];
		for (int i = 0; i < n; i++)
			ranks[i] = effectiveRank(runners.get(i));
		final double[] omega = new double[n];
		final double[] delta = new double[n];
		final double norm = 1.0 / (n - 1);
		for (int i = 0; i < n; i++) {
			double sumG = 0.0;
			double sumH = 0.0;
			for (int k = 0; k < n; k++) {
				if (i == k || ranks[i] == ranks[k])
					continue;
				final double cIk = Math.sqrt(s2Total[i] + s2Total[k]);
				final double diff = (muTotal[i] - muTotal[k]) / cIk;
				final double invC = 1.0 / cIk;
				if (ranks[i] < ranks[k]) {
					final double v = probitV(diff);
					final double w = probitW(diff, v);
					sumG += v * invC;
					sumH += w * invC * invC;
				} else {
					final double negDiff = -diff;
					final double v = probitV(negDiff);
					final double w = probitW(negDiff, v);
					sumG -= v * invC;
					sumH += w * invC * invC;
				}
			}
			omega[i] = s2Total[i] * norm * sumG;
			delta[i] = s2Total[i] * s2Total[i] * norm * sumH;
		}
		// Écriture synchrone (gère proprement un entraîneur/jockey avec
		// plusieurs partants)
		for (int i = 0; i < n; i++) {
			final double denom = s2Ent[i];
			updateEntity(cStates[i], s2C[i], denom, s2Total[i], omega[i], delta[i]);
			updateEntity(jStates[i], s2J[i], denom, s2Total[i], omega[i], delta[i]);
			updateEntity(tStates[i], s2T[i], denom, s2Total[i], omega[i], delta[i]);
			final Participation p = runners.get(i);
			p.setTmMuCheval(cStates[i].mu);
			p.setTmSigmaCheval(Math.sqrt(cStates[i].sigma2));
			p.setTmMuJockey(jStates[i].mu);
			p.setTmSigmaJockey(Math.sqrt(jStates[i].sigma2));
			p.setTmMuEntraineur(tStates[i].mu);
			p.setTmSigmaEntraineur(Math.sqrt(tStates[i].sigma2));
		}
	}

	private String disciplineKey(final Participation p) {
		// Ex : p.getCourse().getTypeCourse().name()
		return "DEFAULT";
	}

	private int effectiveRank(final Participation p) {
		// Place > 0 : rang réel ; null ou <= 0 (disqualifié / arrêté / tombé) :
		// derrière les classés
		final Integer place = p.getPlace();
		return place != null && place > 0 ? place : Integer.MAX_VALUE;
	}

	private Object entityId(final Object entity) {
		// Remplacez par entity.getId() pour éviter de dépendre de
		// equals/hashCode
		return Objects.requireNonNull(entity);
	}

	private RatingState getAndDrift(final Role role, final String disc, final Object id, final double day) {
		final EntityKey key = new EntityKey(role, disc, id);
		RatingState st = states.get(key);
		if (st == null) {
			final double s0 = sigma0ByRole.get(role);
			st = new RatingState(mu0, s0 * s0, day);
			states.put(key, st);
		} else if (day > st.lastDay) {
			st.sigma2 += tau2PerDayByRole.get(role) * (day - st.lastDay);
			st.lastDay = day;
		}
		return st;
	}

	private boolean isNonRunner(final Participation p) {
		// Adaptez selon votre convention pour les non-partants
		return false;
	}

	private void populateIntraRaceFeatures(final List<Participation> runners, final double[] muTotal,
			final double[] sigmaTotal, final long raceSeed) {
		final int n = runners.size();
		double maxMu = Double.NEGATIVE_INFINITY;
		double sumMu = 0.0;
		for (final double m : muTotal) {
			if (m > maxMu)
				maxMu = m;
			sumMu += m;
		}
		final double meanMu = sumMu / n;
		double varMu = 0.0;
		for (final double m : muTotal) {
			final double d = m - meanMu;
			varMu += d * d;
		}
		final double stdMu = Math.sqrt(varMu / n);
		// Rang décroissant sur muTotal
		final Integer[] order = new Integer[n];
		for (int i = 0; i < n; i++)
			order[i] = i;
		Arrays.sort(order, Comparator.comparingDouble((final Integer idx) -> muTotal[idx]).reversed());
		final int[] rankByIdx = new int[n];
		for (int r = 0; r < n; r++)
			rankByIdx[order[r]] = r;
		// Moyennes/min matériels (en ignorant les nulls)
		final Double meanPoids = nullableMean(
				runners.stream().map(p -> p.getPoids() == null ? null : p.getPoids().doubleValue()).toList());
		final Double minDist = nullableMin(
				runners.stream().map(p -> p.getDistance() == null ? null : p.getDistance().doubleValue()).toList());
		final Double meanLogGain = nullableMean(runners.stream().map(
				p -> p.getGainPrecedentCheval() == null ? null : Math.log1p(Math.max(0, p.getGainPrecedentCheval())))
				.toList());
		// Probabilités Monte-Carlo déterministes (top 1 et top 3)
		final int[] winCount = new int[n];
		final int[] top3Count = new int[n];
		final SplittableRandom rng = new SplittableRandom(raceSeed);
		for (int s = 0; s < mcSamples; s++) {
			int i1 = -1, i2 = -1, i3 = -1;
			double v1 = Double.NEGATIVE_INFINITY;
			double v2 = Double.NEGATIVE_INFINITY;
			double v3 = Double.NEGATIVE_INFINITY;
			for (int i = 0; i < n; i++) {
				final double draw = muTotal[i] + sigmaTotal[i] * rng.nextGaussian();
				if (draw > v1) {
					v3 = v2;
					i3 = i2;
					v2 = v1;
					i2 = i1;
					v1 = draw;
					i1 = i;
				} else if (draw > v2) {
					v3 = v2;
					i3 = i2;
					v2 = draw;
					i2 = i;
				} else if (draw > v3) {
					v3 = draw;
					i3 = i;
				}
			}
			if (i1 >= 0) {
				winCount[i1]++;
				top3Count[i1]++;
			}
			if (i2 >= 0)
				top3Count[i2]++;
			if (i3 >= 0)
				top3Count[i3]++;
		}
		for (int i = 0; i < n; i++) {
			final Participation p = runners.get(i);
			p.setTmMuDiffMax(muTotal[i] - maxMu);
			p.setTmMuZScore((muTotal[i] - meanMu) / (stdMu + 1e-6));
			p.setTmMuRankNorm(n == 1 ? 0.0 : (double) rankByIdx[i] / (n - 1));
			p.setTmPWin((double) winCount[i] / mcSamples);
			p.setTmPTop3((double) top3Count[i] / mcSamples);
			p.setPoidsDiffMean(meanPoids != null && p.getPoids() != null ? p.getPoids() - meanPoids : null);
			p.setDistDiffMin(minDist != null && p.getDistance() != null ? p.getDistance() - minDist : null);
			if (meanLogGain != null && p.getGainPrecedentCheval() != null)
				p.setLogGainChevalDiffMean(Math.log1p(Math.max(0, p.getGainPrecedentCheval())) - meanLogGain);
			else
				p.setLogGainChevalDiffMean(null);
		}
	}

	private double raceDay(final Participation p) {
		// Ex : p.getCourse().getDate().toEpochDay()
		return 0.0;
	}

	private void updateEntity(final RatingState st, final double s2Role, final double s2Ent, final double s2Total,
			final double omega, final double delta) {
		final double alpha = s2Role / s2Ent;
		st.mu += alpha * omega;
		final double factor = Math.max(1.0 - s2Role / s2Total * delta, kappa);
		st.sigma2 *= factor;
	}
}
