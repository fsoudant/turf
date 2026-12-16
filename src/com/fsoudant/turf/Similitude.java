package com.fsoudant.turf;

import java.util.ArrayList;

import com.ipl.tools.Parser;
import com.ipl.tools.Tools;

/**
 * @author francoissoudant
 * Créé le 28 juin 2024
 */
/**
 * @author francoissoudant Créé le 28 juin 2024
 */
public class Similitude {
	private static class Resultat implements Cloneable {
		private final char c;
		private final int cible;
		private final int lc;
		private final int lt;
		private final int test;

		/**
		 * @param cible
		 * @param test
		 * @param lc
		 * @param lt
		 */
		public Resultat(final int cible, final int test, final int lc, final int lt, final char c) {
			this.cible = cible;
			this.test = test;
			this.lc = lc;
			this.lt = lt;
			this.c = c;
		}

		@Override
		public boolean equals(final Object o) {
			boolean r = this == o ? true : o == null ? false : o.getClass() == this.getClass();
			if (r && this.cible != -1 && ((Resultat) o).cible != -1)
				// on compare les cibles
				r = this.cible == ((Resultat) o).cible;
			if (r && this.lc != -1 && ((Resultat) o).lc != -1)
				// on compare les indices des cibles
				r = this.lc == ((Resultat) o).lc;
			if (r && this.test != -1 && ((Resultat) o).test != -1)
				// on compare les tests
				r = this.test == ((Resultat) o).test;
			if (r && this.lt != -1 && ((Resultat) o).lt != -1)
				// on compare les indices des tests
				r = this.lt == ((Resultat) o).lt;
			return r;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Object#toString()
		 * @uml.property name="x"
		 */
		@Override
		public String toString() {
			return new StringBuilder()//
					.append(String.valueOf(cible)).append(".").append(String.valueOf(lc)).append("->")//
					.append(String.valueOf(test)).append(".").append(String.valueOf(lt)).append(" =")//
					.append(c).toString();
		}
	}

	public static final String ANSI_BLACK = "\u001B[30m";
	public static final String ANSI_BLUE = "\u001B[34m";
	public static final String ANSI_CYAN = "\u001B[36m";
	public static final String ANSI_GREEN = "\u001B[32m";
	public static final String ANSI_PURPLE = "\u001B[35m";
	public static final String ANSI_RED = "\u001B[31m";
	public static final String ANSI_RESET = "\u001B[0m";
	public static final String ANSI_WHITE = "\u001B[37m";
	public static final String ANSI_YELLOW = "\u001B[33m";
	// private String[] cibles;
	private final ArrayList<Resultat> results = new ArrayList<Resultat>();
	private double similitude;
	// private String[] tests;

	public static void main(final String[] args) {
		final String[] cibles = new String[] { //
				"dunlop-eal", //
				"bot-h", //
				"g-lemoine", //
				"lecuyer-roue-thi", //
				"lemoine-t", //
				"oblin-s", //
				"desrousseaux-francois-xavier", //
				"ch-cuiller", //
				"ch-cuiller", //
				"ch-cuiller", //
				"ch-cuiller", //
				"alfredo-fernandez-fernando-zamorano", //
				"alonso-d-l-p-vic-vidal", //
				"arnaud-lemoine", //
				"anthony-chevrier", //
				"anna-bjork", //
				"allenamento-c-di-di-e-ostan-racing-societa-stable", //
				"douglas-rr", //
				"dominguez-ra", //
				"a-coy-mc-p", //
				"gomez-jgk", //
				"garrett-gomez-jean-kevin", //
				"garrett-gomez-k", //
				"kerrin-mcevoy", //
				"k-mcevoy", //
				"jm-quenu", //
				"lee-w", //
				"james-lee-william", //
				"guinot-lg-lemaire", //
				"julien-leparoux-r", //
				"andrew-j-mcnamara", //
				"andrew-j-mcnamara", //
				"borel-calvin-h", //
				"ch-chalon", //
				"ch-rouchouze", //
				"erik-per-pettersson", //
				"hviid-mads-nielsen", //
				"ch-chemin-christophe-herpin-ph-philippe-s", //
				"patrik-pettersson", //
				"patrik-pettersson", //
				"patrik-pettersson", //
				"patrik-pettersson",//
		};
		final String[] tests = new String[] { //
				"a-dunlop-e-l", //
				"bos-tho", //
				"guillaume-lemoine", //
				"et-lecuyer-roue", //
				"lemoine-th", //
				"lobina-s", //
				"des-fx-rousseaux", //
				"ch-clin", //
				"ch-lecourt", //
				"cartet-ch", //
				"ch-coret", //
				"alfredo-fernan-fernando-zamorano", //
				"a-de-la-pena-v-vidal", //
				"aude-lemoine", //
				"alexandre-chevrier", //
				"anders-bjork", //
				"allenamento-c-di-di-e-ostan-racing-societa-stable", //
				"douglas-r-r", //
				"a-dominguez-ramon", //
				"a-mccoy-p", //
				"garrett-gomez-jk", //
				"gomez-jgk", //
				"gk-gomez", //
				"evoy-k-mc", //
				"evoy-kerrin-mc", //
				"jean-marie-quenu", //
				"james-lee-william", //
				"lee-wj", //
				"geoffrey-lemaire", //
				"jr-leparoux", //
				"a-j-mc-namara", //
				"aj-mcnamara", //
				"borel-ch", //
				"c-chalon", //
				"c-rouchouze", //
				"peter-pettersson", //
				"h-madsen-n", //
				"ch-chemin-christophe-herpin-ph-philippe", //
				"patrik-pettersson", //
				"palle-pettersson", //
				"p-pettersson", //
				"pettersson-pontus", //
		};
		final boolean[] ass = new boolean[] { //
				false, //
				true, //
				false, //
				true, //
				false, //
				true, //
				false, //
				true, //
				true, //
				true, //
				true, //
				false, //
				false, //
				true, //
				true, //
				true, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				true, //
				false, //
				true, //
				false, //
				false, //
				false, //
				false, //
				false, //
				false, //
				true, //
				false, //
				true, //
				false, //
				true, //
				false, //
				true, //
		};
		for (int ix = 0; ix < cibles.length; ix++) {
			final double v = new Similitude(cibles[ix], tests[ix]).getSimilitude();
			final boolean t = v > 0 ^ ass[ix];
			System.out.printf("%s%d %.4f  %s <-> %s%n", !t ? ANSI_CYAN : v == 0 ? ANSI_RED : ANSI_BLACK, ix, v,
					cibles[ix], tests[ix]);
		}
	}

	public Similitude(final String code, final String test) {
		super();
		final String[] codes = code == null ? new String[0] : new Parser(code, ' ').toArrayIgnoreVoid();
		final String[] verif = test == null ? new String[0] : new Parser(test, ' ').toArrayIgnoreVoid();
		similitude = 0;
		for (final String acibles : codes) {
			for (final String atests : verif)
				if (Tools.equals(acibles, atests))
					similitude = 1;
				else {
					final String[] cibles = new Parser(acibles.trim(), '-').toArrayIgnoreVoid();
					final String[] tests = new Parser(atests.trim(), '-').toArrayIgnoreVoid();
					/**
					 * calcul du bonus
					 */
					double b = 0;
					int c = 0;
					for (; c < cibles.length; c++) {
						int t = 0;
						for (; t < tests.length; t++)
							if (cibles[c].length() > 2 && cibles[c].equals(tests[t]) && !Prenom.isPrenom(cibles[c]))
								break;
						if (t < tests.length)
							break;
					}
					if (c < cibles.length)
						b = 0.5;
					/**
					 * calcul de la similarite
					 */
					final double v = (_similaire(cibles, tests, b)//
							+ _similaire(tests, cibles, b))//
							/ 2;
					if (v > similitude || v == 0)
						similitude = v;
					if (similitude == 0)
						break;
				}
			if (similitude == 0)
				break;
		}
	}

	public double getSimilitude() {
		return similitude;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 11 juin 2024 10:52:10
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param cible
	 * @param test
	 * @return
	 */
	private double _similaire(final String[] cibles, final String[] tests, final double bonus) {
		double res = 0;
		int stop = 0;
		final PermutationGenerator permut_c = new PermutationGenerator(cibles.length);
		while (stop < 2000) {
			final int[] perm_c = permut_c.next();
			if (perm_c == null)
				break;
			final PermutationGenerator permut_t = new PermutationGenerator(tests.length);
			while (stop++ < 2000) {
				final int[] perm_t = permut_t.next();
				if (perm_t == null)
					break;
				double val = 0;
				results.clear();
				for (final int c : perm_c) {
					int ic = 0;
					int ix = 0;
					for (; ix < perm_t.length; ix++) {
						final int t = perm_t[ix];
						boolean deb = false;
						for (int it = 0; it < tests[t].length() && ic < cibles[c].length(); it++)
							if (cibles[c].charAt(ic) == tests[t].charAt(it)
									&& !results.contains(new Resultat(-1, t, -1, it, ' '))) {
								results.add(new Resultat(c, t, ic, it, cibles[c].charAt(ic)));
								ic++;
								deb = true;
							} else if (deb) {
								ix = 0;
								break;
							}
					}
				}
				/**
				 * validation de la combinaison
				 */
				/**
				 * Test 1 <br>
				 * les cibles retenues (results) doivent : <br>
				 * - commencer par le premier caractere du test<br>
				 * - ne pas avoir de trou de caractères (indices croissants de 0
				 * à N)
				 */
				int c = 0;
				for (; c < cibles.length; c++) {
					int t = 0;
					for (; t < tests.length; t++) {
						int lt = -1;
						int ix = 0;
						for (; ix < results.size(); ix++) {
							final Resultat r = results.get(ix);
							if (r.cible == c && r.test == t)
								if (lt < 0 || r.lt == lt)
									lt = r.lt + 1;
								else
									break;
						}
						if (ix < results.size())
							break;
					}
					if (t < tests.length)
						break;
				}
				if (c != cibles.length)
					continue;
				/**
				 * Test 2 <br>
				 * Calcul de la longueur de chaque cible dans les résulats<br>
				 * <br>
				 * Dans un résultat, la différence entre l'indice de la cible et
				 * du test correspondant doit etre inférieur à 4
				 */
				final int[] lenc = new int[cibles.length];
				int i = 0;
				for (; i < cibles.length; i++) {
					for (int j = 0; j < cibles[i].length(); j++) {
						final int ix = results.indexOf(new Resultat(i, -1, j, -1, ' '));
						if (ix >= 0 && Math.abs(j - results.get(ix).lt) < 4)
							lenc[i]++;
						else
							break;
					}
					if (lenc[i] < 1)
						break;
				}
				if (i != cibles.length)
					continue;
				/**
				 * Test 3 <br>
				 * Calcul de la longueur de chaque test dans les résulats<br>
				 * <br>
				 * Dans un résultat, la différence entre l'indice de la test et
				 * de la cible corespondant doit etre inférieur à 4
				 */
				final int[] lent = new int[tests.length];
				i = 0;
				for (; i < tests.length; i++) {
					for (int j = 0; j < tests[i].length(); j++) {
						final int ix = results.indexOf(new Resultat(-1, i, -1, j, ' '));
						if (ix >= 0 && Math.abs(j - results.get(ix).lc) < 4)
							lent[i]++;
						else
							break;
					}
					if (lent[i] < 1)
						break;
				}
				if (i != tests.length)
					continue;
				// solution recevable
				/**
				 * Test 4 <br>
				 * vérification des longeurs ok si<br>
				 * la longeur de la chaine de chaque chaine = <br>
				 * -la longeur de la cible <br>
				 * ou <br>
				 * - la longeur des tests mis en oeuvre
				 */
				i = 0;
				int complet = 0;
				for (; i < cibles.length; i++)
					if (lenc[i] == cibles[i].length()) {
						if (cibles[i].length() > 2)
							complet++;
					} else {
						int ix = 0;
						for (; ix < results.size(); ix++)
							if (results.get(ix).cible == i) {
								final int t = results.get(ix).test;
								if (lent[t] < tests[t].length())
									break;
								else if (tests[t].length() > 2)
									complet++;
							}
						if (ix < results.size())
							break;
					}
				if (complet <= 0 || i != cibles.length)
					continue;
				/**
				 * calcul du score <br>
				 */
				int t = 0;
				for (final String v : tests)
					t += v.length();
				for (final String v : cibles)
					t += v.length();
				val = (double) (results.size() << 1) / t;
				if (val > res)
					res = val;
				if (res > 0.7)
					stop = 3000;
			}
		}
		if (res > 0) {
			res += bonus;
			res /= 1.5;
		}
		return res;
	}
}
