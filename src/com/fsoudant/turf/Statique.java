/**
 *
 */
package com.fsoudant.turf;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fsoudant.smtp.SmtpConfig;
import com.ipl.persistanceClient.Connexion;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.persistanceServeur.Acces;
import com.ipl.persistanceServeur.ConfigPersistanceParser;
import com.ipl.persistanceServeur.Utilisateur;
import com.ipl.persistanceServeur.sql.BaseSQLite;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Parser;

/**
 * @author fsoudant Créé le 24 déc. 2021
 */
public class Statique {
	public static float A = 1.5f;
	public static int Cheval = 1;
	public static int D = 400;
	public static int Hippodrome = 2;
	public static int I_RANK = 1000;
	public static int JockEntr = 0;
	public static int K = 32;
	private static final Pattern[][] pats = new Pattern[3][];
	private static String[][] sts = new String[][] { { //
			// Jockeys et Entraineurs
			"\\(.*\\)", //
			"\\br[eé]serviste\\b", "\\br[eé]serve\\b", //
			"\\br[eé]s\\b", "n° ", //
			"\\bmiss\\.?\\b", "\\bmrs\\.?\\b", "\\bms\\.?\\b", "\\bmr\\.?\\b", "\\bmme\\.?\\b", "\\bmlle\\.?\\b",
			"\\bmelle\\.? ", "\\bfrau\\.? ", //
			//
			"\\bbelgien$", // 13
			"\\bfrankreich$", //
			"\\bfrankreic$", //
			"\\bslowenien$", //
			"\\bschweden$", //
			"\\bschwe$", //
			"\\bniederlande$", //
			"\\bniederland$", //
			"\\bniederla$", //
			"\\bnieder$", //
			"\\bengland$", //
			"\\btschechien$", //
			"\\btschechi$", //
			"\\birland$", //
			"\\bslowakei$", //
			"\\bpolen$", //
			"\\bnorwegen$", //
			}, //
				// Chevaux
			{ "\\bcheval\\b", "\\bfinaliste\\b" }, //
			//
			// Hippodrome
			{ "\\(.*\\)", "\\[.*\\]", "\\bmidi\\b", "\\bsoir\\b", "\\bmatin.e\\b", "\\btrot\\b" } };
	static {
		for (int i = 0; i < pats.length; i++) {
			pats[i] = new Pattern[sts[i].length];
			for (int ix = 0; ix < sts[i].length; ix++)
				pats[i][ix] = Pattern.compile(sts[i][ix]);
		}
	}

	public static void connect() throws ApplicationException, IOException {
		//
		final SmtpConfig smtp = new SmtpConfig();
		smtp.setHost("smtp-mail.outlook.com");
		smtp.setPort(Integer.valueOf(587));
		smtp.setUser("Francois.Soudant@HotMail.com");
		smtp.setPassword("K@r@mel13861!");
		ConfigPersistanceParser.setSmtpConfig(smtp);
		//
		final BaseSQLite osc = new BaseSQLite(System.getProperty("user.home"), "1", "turf", "com.fsoudant.turf");
		// final BaseH2 osc = new BaseH2(System.getProperty("user.home"), "1",
		// "turf", "com.fsoudant.turf");
		ConfigPersistanceParser.addBase(osc);
		//
		final Utilisateur uti = new Utilisateur();
		uti.setLogin("fsoudant");
		uti.setPassword("bistrot");
		uti.setNom(uti.getLogin());
		uti.setPrenom(uti.getLogin());
		uti.addAcces(new Acces("fsoudant", "bistrot", osc, uti));
		ConfigPersistanceParser.addUtilisateur(uti);
		//
		final Connexion c = Connexion.newConnexion(null, null, ObjetPersistant.CLASSIC, true);
		c.connect("", uti.getLogin(), uti.getPassword(), 60, "", "");
		ObjetPersistant.setConnexion(c);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 25 oct. 2024 20:14:58
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @param cheval
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static String createCode(final String nom, final int type) throws ApplicationException, IOException {
		if (nom == null)
			return null;
		// suppression des accents et mise en minuscule
		StringBuilder s = new StringBuilder(
				Normalizer.normalize(nom.toLowerCase().replace('ø', 'o').replace("æ", "ae").replace("œ", "oe"),
						Normalizer.Form.NFKD).replaceAll("[^\\p{ASCII}]", ""));
		// suppression de tous les caractères autres que alphabétiques en début
		// de chaine
		for (int ix = 0; ix < s.length(); ix++) {
			final char c = s.charAt(ix);
			switch (c) {
				case '/':
					// remplace les / par un espace
					s.setCharAt(ix, ' ');
					break;
				case '.':
					// ajoute un espace derriere un point
					if (ix < s.length() - 1 && s.charAt(ix + 1) != ' ')
						s.insert(ix + 1, ' ');
					s.deleteCharAt(ix--); // suppression .
					break;
				case ' ':
					if (ix < s.length() - 1 && s.charAt(ix + 1) == ' ')
						s.deleteCharAt(ix + 1);
					break;
				case '\'':
					// suppression de l'espace derriere '
					if (ix < s.length() - 1 && s.charAt(ix + 1) == ' ')
						s.deleteCharAt(ix + 1);
					s.deleteCharAt(ix--); // suppression '
					break;
				default:
					if (c < 'A' || c > 'Z' && c < 'a' || c > 'z')
						s.deleteCharAt(ix--);
					break;
			}
		}
		final String[] champs = new Parser(s.toString().trim(), ' ').toArrayIgnoreVoid();
		if (type == JockEntr || type == Cheval)
			Arrays.sort(champs, 0, champs.length, String::compareTo);
		s = new StringBuilder();
		for (int idx = 0; idx < champs.length; idx++) {
			if (type == JockEntr && idx > 0)
				s.append('-');
			s.append(champs[idx]);
		}
		return s.length() == 0 ? null : s.toString();
	}

	public static void main(final String... args) {
		try {
			final String[] noms = new String[] { //
					"mr.lemiere", //
					"mr r lemiere", //
					"mlle. sylvie soudant", //
					"mlle Hélène Soudant", //
					"reserviste françois soudant", //
					"réserviste françois soudant", //
					"françois soudantréserviste", //
					"d. cuquemelle", //
					"david romero flores", //
					"dm. williams", //
					"ms jer. stromstedt", //
					"mme jer. stromstedt", //
					"mme. jer. stromstedt", //
					"lucas vandamme", //
					"hendriks willemm", //
					"hendriks willemm niederlande", //
					"hendriks niederlande willemm", //
					"hendriks niederlande", //
					"jake noorman(r3)",//
			};
			for (final String n : noms)
				System.out.println(n + " --> " + normaliseNom(n, JockEntr));
			final String[] hippo = new String[] { //
					"WOLVEGA (PAYS-BAS)", //
					"OMER ST ", //
					"ST OMER", //
					"SAINT-CLOUD MIDI", //
					"SAINT - CLOUD MIDI", //
					"MARCQ TROT", //
					"ST PAUL/TERNOISE", //
					"ST PAUL / TéRNOISE", //
					"(FRANCE) TERNOISE", //
					"TERNOISE (FRANCE) ",//
			};
			for (final String n : hippo)
				System.out.println(n + " --> " + normaliseNom(n, Hippodrome));
		} catch (final Exception e) {
			e.printStackTrace();
		}
		System.exit(0);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 oct. 2024 20:00:55
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @param type
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static String normaliseNom(String nom, final int type) throws ApplicationException, IOException {
		if (nom == null)
			return null;
		nom = nom.trim().toLowerCase().replace("ã©", "é").replace("ã³", "o").replace("&#039;", "'");
		// suppression des accents pour les hippodromes
		if (type == Hippodrome)
			nom = Normalizer.normalize(nom, Normalizer.Form.NFD).replaceAll("[\u0300-\u036F]", "");
		//
		StringBuilder s = new StringBuilder(nom);
		// suppression de tous les caractères autres que alphabétiques en début
		// de chaine
		while (s.length() > 0) {
			if (Character.getType(s.charAt(0)) == Character.LOWERCASE_LETTER)
				break;
			s.deleteCharAt(0);
		}
		for (int ix = 0; ix < s.length(); ix++) {
			final char c = s.charAt(ix);
			// suppression de tous les chiffres
			if (Character.isDigit(c)) {
				s.deleteCharAt(ix--);
				continue;
			}
			switch (c) {
				case '-':
				case '_':
				case ',':
					// remplace les -_, par un espace
					s.setCharAt(ix, ' ');
					break;
				case '/':
					// remplace / par un espace sauf pour hippodrome : sur
					s.setCharAt(ix, ' ');
					if (type == Hippodrome) {
						s.insert(++ix, 's');
						s.insert(++ix, 'u');
						s.insert(++ix, 'r');
						s.insert(++ix, ' ');
					}
					break;
				case '.':
					// ajoute un espace derriere un point
					if (ix < s.length() - 1 && s.charAt(ix + 1) != ' ')
						s.insert(++ix, ' ');
					break;
				case '\'':
					// suppression de l'espace derriere un '
					// le caractère suivant ' en majuscule
					if (ix < s.length() - 1)
						if (s.charAt(ix + 1) == ' ' && (ix <= 1 || s.charAt(ix - 1) == ' '))
							s.deleteCharAt(ix + 1);
						else
							s.setCharAt(ix + 1, Character.toUpperCase(s.charAt(ix + 1)));
					break;
				case '&':
					// espace devant et derrière &
					if (ix > 0 && s.charAt(ix - 1) != ' ')
						s.insert(++ix - 1, ' ');
					if (ix < s.length() - 1) {
						if (s.charAt(ix + 1) == '.')
							s.deleteCharAt(ix + 1);
						if (s.charAt(ix + 1) != ' ')
							s.insert(++ix, ' ');
					}
					break;
				case 's':
					// change " st " par " saint " pour les hippodromes
					if (type != Hippodrome)
						break;
					if (ix > 0 && s.charAt(ix - 1) != ' ')
						break;
					if (ix >= s.length() - 1 || s.charAt(ix + 1) != 't')
						break;
					if (ix >= s.length() - 2 || s.charAt(ix + 2) != ' ')
						break;
					s.insert(++ix, 'a');
					s.insert(++ix, 'i');
					s.insert(++ix, 'n');
					break;
				default:
					break;
			}
		}
		// suppression des réservistes, des mme,mlle mr.....
		for (final Pattern pat : pats[type]) {
			if (type == JockEntr && pat.pattern().charAt(pat.pattern().length() - 1) == '$') {
				// le pattern de la liste des pays rencontrée fini par $
				// la chaine doit avoir au moins trois espaces
				int n = 0;
				for (int c = 0; c < s.length(); c++)
					if (s.charAt(c) == ' ')
						n++;
				if (n < 2)
					continue;
			}
			while (true) {
				final Matcher matcher = pat.matcher(s);
				if (matcher.find())
					s.delete(matcher.start(), matcher.end());
				else
					break;
			}
		}
		final Parser p = new Parser(s.toString().trim(), ' ');
		final ArrayList<String> ar = new ArrayList<>();
		for (int i = 0, l = p.getNbrField(); i < l; i++) {
			String ss = p.getNextField();
			if (ss == null || ss.length() == 0)
				continue;
			if (".".equals(ss))
				continue;
			ss = ss.trim();
			final StringBuilder sb = new StringBuilder();
			sb.append(Character.toUpperCase(ss.charAt(0)));
			if (ss.charAt(0) != '&') {
				sb.append(ss.substring(1));
				if (type == JockEntr && sb.length() == 1)
					sb.append('.');
			}
			ar.add(sb.toString());
		}
		// recherche des prénoms
		final boolean[] prenoms = new boolean[ar.size()];
		if (type == JockEntr)
			for (int ix = 0; ix < ar.size(); ix++) {
				// c'est un prenom si il fini par un point
				prenoms[ix] = ar.get(ix).indexOf('.') >= 0;
				if (!prenoms[ix])
					// le & est considere comme prenom si le champs precedent
					// est un
					// prénom
					prenoms[ix] = ix > 0 && prenoms[ix - 1] && ar.get(ix).indexOf('&') >= 0;
			}
		//
		s = new StringBuilder();
		for (final boolean prenom : new boolean[] { true, false })
			for (int ix = 0; ix < ar.size(); ix++)
				if (prenom == prenoms[ix]) {
					if (s.length() > 0)
						s.append(' ');
					s.append(ar.get(ix));
				}
		if (s.length() > 0 && s.charAt(s.length() - 1) == '&')
			s = s.deleteCharAt(s.length() - 1);
		while (s.length() > 0 && s.charAt(s.length() - 1) == ' ')
			s = s.deleteCharAt(s.length() - 1);
		return s.length() == 0 ? null : s.toString();
	}

	public static <T extends ObjetPersistant> CollectionSet<T> selectByNom(final Class<T> classe, final String nom)
			throws ApplicationException, IOException {
		CollectionSet<T> col = new CollectionSet<>();
		if (nom != null && nom.length() > 0) {
			final String[] parts = new Parser(nom, ' ').toArrayIgnoreVoid();
			int dim = 1;
			if (parts.length > 7)
				// factorielle 5=120, factorielle 6=720, factorielle(7)=5040,
				// .....
				col = ObjetPersistant.retrieveWhere(classe, "where nom like '?1'", new String[] { nom }, -1);
			else {
				/**
				 * remplacement des . par % et calcul de la dimension
				 * (factorielle)
				 */
				for (int idx = 0; idx < parts.length; idx++) {
					parts[idx] = parts[idx].replace('.', '%');
					dim *= idx + 1;
				}
				final PermutationGenerator per = new PermutationGenerator(parts.length);
				final int max = 900; // nbr elements / Requete
				final int amax = dim / max; // nbre de requetes
				for (int a = 0; a <= amax; a++) {
					// par a paquets de taille=max
					final int bmax = a == amax ? dim % max : max;
					final StringBuilder req = new StringBuilder("where");
					final String[] strs = new String[bmax];
					int ix = 0;
					for (int b = 0; b < bmax; b++) {
						final int[] idx = per.next();
						if (ix > 0)
							req.append(" or");
						req.append(" nom like '?").append(String.valueOf(ix + 1)).append('\'');
						final StringBuilder ss = new StringBuilder();
						for (int i = 0; i < idx.length; i++) {
							if (i > 0)
								ss.append(' ');
							ss.append(parts[idx[i]]);
						}
						strs[ix++] = ss.toString();
					}
					for (final T e : ObjetPersistant.retrieveWhere(classe, req.toString(), strs, -1))
						if (new Parser(e.toString(), ' ').toArrayIgnoreVoid().length == parts.length)
							col.add(e);
				}
			}
		}
		return col;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 25 oct. 2024 20:15:02
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param v
	 * @param max
	 * @param min
	 * @param k
	 * @param inverse
	 * @return
	 */
	public static double v2k(final double v, final double max, final double min, final double k,
			final boolean inverse) {
		final double d = max - min;
		final double dif = inverse ? max - v : v - min;
		final double r = d == 0.0d //
				? 0.5d * k //
				// ? 0.0d
				: dif * k / d;
		if (r < 0)
			System.out.println(r);
		return r;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 7 déc. 2024 18:28:13
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param v
	 * @param max
	 * @param min
	 * @param k
	 * @param inverse
	 * @return
	 */
	public static double vm2k(final double v, final double moy, final double k, final boolean inverse) {
		double r = moy == 0.0d //
				? 0.5d * k //
				: 0.5d * k * v / moy;
		if (inverse)
			r = 1 - r;
		if (r < 0)
			// System.out.println("<0!!");
			r = 0;
		if (r > 1)
			// System.out.println(">1!!");
			r = 1;
		return r;
	}

	/**
	 *
	 */
	public Statique() {
		// TODO Auto-generated constructor stub
	}
}
