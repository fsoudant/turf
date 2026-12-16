/**
 *
 */
package com.fsoudant.turf.rating;

import java.util.HashMap;

/**
 * @author fsoudant Cr�� le 2 avr. 2022
 */
public class EloOld {
	/**
	 *
	 */
	public EloOld() {
		// TODO Auto-generated constructor stub
	}

	/**
	 * Calculate rating for 2 players
	 *
	 * @param player1Rating The rating of Player1
	 * @param player2Rating The rating of Player2
	 * @param outcome A string representing the game result for Player1 "+"
	 *            winner "=" draw "-" lose
	 * @return New player rating
	 */
	public int calculate2PlayersRating(final int player1Rating, final int player2Rating, final String outcome) {
		double actualScore;
		// winner
		if (outcome.equals("+"))
			actualScore = 1.0;
		// draw
		else if (outcome.equals("="))
			actualScore = 0.5;
		// lose
		else if (outcome.equals("-"))
			actualScore = 0;
		// invalid outcome
		else
			return player1Rating;
		// calculate expected outcome
		final double exponent = (double) (player2Rating - player1Rating) / 400;
		final double expectedOutcome = 1 / (1 + Math.pow(10, exponent));
		// K-factor
		final int K = 32;
		// calculate new rating
		final int newRating = (int) Math.round(player1Rating + K * (actualScore - expectedOutcome));
		return newRating;
	}

	/**
	 * Calculate ELO rating for multiplayer Formula used to calculate rating for
	 * Player1 NewRatingP1 = RatingP1 + K * (S - EP1) Where: RatingP1 = current
	 * rating for Player1 K = K-factor S = actualScore (1 win, 0 lose) EP1 = Q1
	 * / Q1 + Q2 + Q3 Q(i) = 10 ^ (RatingP(i)/400)
	 *
	 * @param usersRating A HashMap<UserId, Rating> keeping users id and current
	 *            rating
	 * @param userIdWinner The userId of the winner
	 * @return A HashMap<UserId, Rating> with new rating
	 */
	public HashMap<Integer, Integer> calculateMultiplayer(final HashMap<Integer, Integer> usersRating,
			final int userIdWinner) {
		if (usersRating.size() == 0)
			return usersRating;
		final HashMap<Integer, Integer> newUsersPoints = new HashMap<>();
		// K-factor
		final int K = 32;
		// Calculate total Q
		double Q = 0.0;
		for (final int userId : usersRating.keySet())
			Q += Math.pow(10.0, (double) usersRating.get(userId) / 400);
		// Calculate new rating
		for (final int userId : usersRating.keySet()) {
			/**
			 * Expected rating for an user E = Q(i) / Q(total) Q(i) = 10 ^
			 * (R(i)/400)
			 */
			final double expected = Math.pow(10.0, (double) usersRating.get(userId) / 400) / Q;
			/**
			 * Actual score is 1 - if player is winner 0 - if player losses
			 * (another option is to give fractions of 1/number-of-players
			 * instead of 0)
			 */
			final int actualScore = userIdWinner == userId ? 1 : 0;
			// new rating = R1 + K * (S - E);
			final int newRating = (int) Math.round(usersRating.get(userId) + K * (actualScore - expected));
			// Add to HashMap
			newUsersPoints.put(userId, newRating);
		}
		return newUsersPoints;
	}

	/**
	 * Determine the rating constant K-factor based on current rating
	 *
	 * @param rating Player rating
	 * @return K-factor
	 */
	public int determineK(final int rating) {
		int K;
		if (rating < 2000)
			K = 32;
		else if (rating >= 2000 && rating < 2400)
			K = 24;
		else
			K = 16;
		return K;
	}
}
