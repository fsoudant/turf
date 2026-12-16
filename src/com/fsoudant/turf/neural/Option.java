package com.fsoudant.turf.neural;

public class Option {
	public static boolean AGE = true;
	public static boolean CORDE = true;
	public static boolean COTE = true;
	public static boolean DISTANCE = true;
	public static boolean ELO_CHEVAL = true;
	public static boolean ELO_ENTRAIN = true;
	public static boolean ELO_JOCKEY = true;
	public static boolean GAIN_CHEVAL = true;
	public static boolean GAIN_ENTRAIN = true;
	public static boolean GAIN_JOCKEY = true;
	public static boolean MOYENNE = true;
	public static boolean POIDS = true;

	public static String String() {
		final StringBuffer sb = new StringBuffer("Paramètres\n");
		sb.append("Variables en entrée :\n");
		sb.append("          Corde : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("          Poids : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("       Distance : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("           Cote : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("            Age : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("     Elo Cheval : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append(" Elo Entraineur : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("     Elo Jockey : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("    Gain Cheval : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("Gain Entraineur : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("    Gain Jockey : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("Paramètres de calcul :\n");
		sb.append("Variation autour de la moyenne : ").append(CORDE ? "oui" : "non").append('\n');
		sb.append("Paramètres du réseau :\n");
		sb.append("Variation autour de la moyenne : ").append(CORDE ? "oui" : "non").append('\n');
		return sb.toString();
	}
}
