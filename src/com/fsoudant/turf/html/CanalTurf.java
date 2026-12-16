package com.fsoudant.turf.html;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintStream;
import java.net.MalformedURLException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Locale;

import com.fsoudant.turf.Cheval;
import com.fsoudant.turf.Course;
import com.fsoudant.turf.Entraineur;
import com.fsoudant.turf.Hippodrome;
import com.fsoudant.turf.Jockey;
import com.fsoudant.turf.Participant;
import com.fsoudant.turf.Participation;
import com.fsoudant.turf.Statique;
import com.fsoudant.turf.TypeCheval;
import com.fsoudant.turf.TypeCourse;
import com.fsoudant.turf.TypeFer;
import com.ipl.html.SecureHtml;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Parser;
import com.ipl.tools.StringFinder;
import com.ipl.tools.StringOutputStream;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 4 sept. 2014
 */
public class CanalTurf extends SecureHtml {
	private final static class Autorise implements Comparable<Autorise> {
		private final String classe;
		private final String code;
		private final String id;

		/**
		 * @param s
		 */
		public Autorise(final String s) {
			super();
			final Parser p = new Parser(s, '\t');
			classe = p.getNextField();
			code = p.getNextField();
			id = p.getNextField();
		}

		/**
		 * @param s
		 */
		public Autorise(final String classe, final String code, final String id) {
			super();
			this.classe = classe;
			this.code = code;
			this.id = id;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Comparable#compareTo(java.lang.Object)
		 * @uml.property name="x"
		 */
		@Override
		public int compareTo(final Autorise o) {
			// comparaison classes
			int r = Tools.compareTo(this.classe, o.classe, false);
			if (r == 0)
				// comparaison Codes
				r = Tools.compareTo(this.code, o.code, false);
			return r;
		}

		/**
		 * (non-Javadoc)
		 *
		 * @see java.lang.Object#equals(java.lang.Object)
		 * @uml.property name="x"
		 */
		@Override
		public boolean equals(final Object o) {
			boolean r = this == o ? true : o == null ? false : o.getClass() == this.getClass();
			if (r)
				// classes identiques?
				r = Tools.equals(this.classe, ((Autorise) o).classe);
			if (r)
				// Codes identiques ?
				r = Tools.equals(this.code, ((Autorise) o).code);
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
			return new StringBuilder(classe).append(' ').append(code).toString();
		}
	}

	private final static String[] balises = new String[] { "n°", "Cheval", "Corde", "Def", "/Entr", "Poids", "Dist",
			"Val", "à 10h" };
	private final static Collator co = Collator.getInstance(Locale.FRENCH);
	private final static int MOD_LIBRE = 0;
	private final static int MOD_STOP = 1;
	private final static int MOD_TRACE = 2;
	private final ArrayList<Autorise> autorises = new ArrayList<Autorise>();
	private int mode = MOD_TRACE;
	private final int[] noBalises = new int[balises.length];
	private PrintStream w = null;
	static {
		// Comparaison sans tenir compte des accents
		co.setStrength(Collator.PRIMARY);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 4 sept. 2014 19:03:06
	 * @uml.property name="x"
	 * @author: fsoudant
	 * @param args
	 */
	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 20 janv. 2024 18:17:47
	 * @uml.property name="x"
	 * @author: francoissoudant hukkik
	 * @param args
	 */
	public static void main(final String[] args) {
		CanalTurf canal = null;
		try {
			Statique.connect();
			// date des premières courses :(2005, 8, 11)
			java.sql.Date deb = Course.getDerniereDate();
			final File f = new File(Tools.getDossierParDefaut(), "date.prp");
			if (f != null && f.exists()) {
				final byte[] buff = new byte[128];
				try (FileInputStream in = new FileInputStream(f)) {
					in.read(buff);
					in.close();
				}
				deb = new java.sql.Date(Tools.stringToSqlDate(new String(buff)).getTime() - Tools.JOUR * 4);
			}
			// deb = Tools.getSqlDate(2026, 5, 28);
			final java.sql.Date fin = new java.sql.Date(Tools.currentSqlDate().getTime() + Tools.JOUR);
			// fin = Tools.getSqlDate(2026, 10, 4);
			// fin = deb;
			// f = null;
			canal = new CanalTurf();
			canal.mode = MOD_LIBRE;
			// canal.mode = MOD_TRACE;
			// canal.mode = MOD_STOP;
			final File c = new File(Tools.getDossierParDefaut(), "Autorise.txt");
			try (BufferedReader br = new BufferedReader(new FileReader(c))) {
				while (true) {
					final String s = br.readLine();
					if (s == null)
						break;
					final Autorise a = new Autorise(s);
					if (!canal.autorises.contains(a))
						canal.autorises.add(a);
				}
			}
			canal.w = new PrintStream(new FileOutputStream(Tools.getDossierParDefaut() + "/CanalTurf.csv", true), true);
			int fois = 0;
			for (; deb.getTime() <= fin.getTime(); deb = new java.sql.Date(deb.getTime() + Tools.JOUR)) {
				System.out.println(Tools.dateToString(deb, null));
				if (f != null)
					try (FileOutputStream out = new FileOutputStream(f)) {
						out.write(Tools.dateToString(deb, null).getBytes());
						out.flush();
						out.close();
					}
				canal.makeArchive(deb);
				fois++;
				if (fois == 122) {
					fois = 0;
					ObjetPersistant.execute("com.fsoudant.turf", "pragma optimize;", null, 0);
					ObjetPersistant.deconnect();
					Statique.connect();
					// ObjetPersistant.execute("com.fsoudant.turf", "pragma
					// vacuum;", null, 0);
				}
			}
		} catch (final Exception e) {
			e.printStackTrace();
		} finally {
			if (canal != null && canal.w != null)
				canal.w.close();
			ObjetPersistant.deconnect();
		}
	}

	private static String[] filtreBalise(final String str) {
		final ArrayList<String> ar = new ArrayList<>();
		if (str != null && str.trim().length() > 0) {
			int d = 0;
			char c = '<';
			boolean run = true;
			while (run) {
				int f = str.indexOf(c, d);
				if (f < 0) {
					run = false;
					f = str.length();
				}
				if (f > d) {
					final String s = str.substring(d, f).trim().replace("&nbsp;", " ");
					if (ar.size() > 0) {
						final int i = ar.size() - 1;
						if (s.equals("/strong") && ar.get(i).equals("strong")//
								|| s.equals("/small") && ar.get(i).equals("small"))
							ar.add("");
					}
					ar.add(s);
				}
				d = f + 1;
				c = c == '<' ? '>' : '<';
			}
		}
		return ar.toArray(new String[ar.size()]);
	}

	public CanalTurf()
			throws KeyManagementException, NoSuchAlgorithmException, KeyStoreException, MalformedURLException {
		super();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 10 nov. 2024 21:19:28
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param deb
	 * @throws MalformedURLException
	 * @throws IOException
	 * @throws ApplicationException
	 * @throws InterruptedException
	 */
	public void makeArchive(final java.sql.Date deb)
			throws MalformedURLException, IOException, ApplicationException, InterruptedException {
		String pageXml = null;
		String pagePronoXml = null;
		String pageResultXml = null;
		int i;
		// récupération final du n° final de course;
		// Récupération du n° final de cheval
		try {
			/**
			 *
			 */
			for (i = 0; i < 10; i++)
				try {
					pageXml = this.getPage("https://www.canalturf.com/courses_archives.php?date="
							+ Tools.dateToString(deb, "yyyy-MM-dd")).toStringEncoded();
					// page2File(pageXml, "canalTurf");
					break;
				} catch (final IOException e1) {
					if (i == 9)
						throw e1;
					Tools.sleep(10000);
				}
			/**
			 *
			 */
			final CollectionSet<Key> colr = ObjetPersistant.execute("com.fsoudant.turf",
					"select rc/100 from course where dateCourse=?1 group by rc/100;",
					new Object[] { Long.valueOf(deb.getTime()) }, -1);
			final StringFinder sf = new StringFinder(new StringFinder(pageXml).getString(
					new String[] { "<div class=\"panel-group accordion\" id=\"acc-listecourses\">" },
					new String[] { "<div class=\"col-md-4\">" }));
			int reunion = 0;
			while (true) {
				/**
				 * Pour chaque réunion
				 */
				reunion++;
				final StringFinder reunions = new StringFinder(
						sf.getString(new String[] { "<div class=\"panel panel-bordered panel-dark\">" }, //
								new String[] { "</li></div></div></div></div>" }) + "</li>");
				String s = reunions.getString(new String[] { "<span class=\"text-lg\">" }, new String[] { "</span>" });
				if (s == null)
					break;
				s = s.substring(s.indexOf('-') + 1).trim();
				Hippodrome hippodrome = Hippodrome.getHippodromeParNom(s);
				if (hippodrome == null) {
					hippodrome = new Hippodrome(s);
					hippodrome.save();
					// throw new ApplicationException("Création d'hippodrome non
					// autorisée : " + hippodrome.getCode());
				}
				for (final Key k : colr) {
					final int rc = ((Integer) k.get(0)).intValue();
					if (rc == reunion) {
						colr.remove(k);
						break;
					}
				}
				/**
				 * toutes les courses répertoriées pour cette réunion
				 */
				final CollectionSet<Course> cs = Course.getCourses(deb, Integer.valueOf(reunion));
				/**
				 * pour chaque course
				 */
				while (true) {
					final StringFinder courses = new StringFinder(reunions.getString(
							new String[] { "<li class=\"list-group-item list-item-sm text-overflow\">" },
							new String[] { "</li>" }));
					int numero;
					try {
						numero = Integer.parseInt(courses.getString(new String[] { "<span class=\"badge ", ">" },
								new String[] { "</span>" }));
					} catch (final Exception e2) {
						// fin des courses pour cet hippodrome
						break;
					}
					s = courses.getString(new String[] { "<br/>" }, new String[] { "<br/>" });
					if (s == null)
						break;
					//
					Course course = Course.getCourse(deb, Integer.valueOf(reunion), Integer.valueOf(numero));
					if (course == null)
						course = new Course(deb, Integer.valueOf(reunion), Integer.valueOf(numero));
					else
						cs.remove(course);
					course.setHippodrome(hippodrome);
					course.setVersion(Integer.valueOf(1));
					s = s.trim();
					int d = s.indexOf('-');
					course.setTypeCourse(TypeCourse.getTypeCourse(s.substring(0, d)));
					d++;
					int f = s.indexOf('-', d);
					String v = s.substring(d, f).replace('m', ' ').trim();
					if (v.length() > 0)
						try {
							course.setDistance(Integer.decode(v));
						} catch (final Exception e) {
						}
					v = s.substring(f + 1).replace(".", "").replace("&euro;", "").replace(" ", "");
					if (v.length() > 0)
						try {
							course.setDotation(Integer.valueOf(Integer.parseInt(v) / 100));
						} catch (final Exception e) {
						}
					// course.save();
					/**
					 * traitement des chevaux au départ
					 */
					final String pronos = courses.getString(
							new String[] { "<a href=\"https://www.canalturf.com/pronostics-PMU" }, new String[] { ">" },
							true);
					d = pronos.indexOf('"') + 1;
					f = pronos.indexOf('"', d);
					/**
					 *
					 */
					for (i = 0; i < 10; i++)
						try {
							pagePronoXml = getPage(pronos.substring(d, f)).toStringEncoded();
							// page2File(pagePronoXml, "canalTurfProno");
							break;
						} catch (final IOException e1) {
							if (i == 9)
								throw e1;
							Tools.sleep(10000);
						}
					/**
					 *
					 */
					final String head = new StringFinder(pagePronoXml).getString(new String[] { "<thead", ">", "<tr>" },
							new String[] { "</thead>" });
					final String[] sis = filtreBalise(head);
					for (int ii = 0; ii < balises.length; ii++) {
						noBalises[ii] = -1;
						for (int ij = 0; ij < sis.length; ij++)
							if (sis[ij].contains(balises[ii])) {
								noBalises[ii] = ij / 3;
								break;
							}
					}
					int td = 0;
					i = -1;
					while (true) {
						i = head.indexOf("<th", i + 1);
						if (i < 0)
							break;
						td++;
					}
					ArrayList<Integer> nos = course.isRetrieve() ? new ArrayList<Integer>() : null;
					final StringFinder sfp = new StringFinder(new StringFinder(pagePronoXml)
							.getString(new String[] { "<tbody>" }, new String[] { "</tbody>" }));
					while (true) {
						/**
						 * pour chaque cheval au départ
						 */
						final StringFinder chevalDep = new StringFinder(
								sfp.getString(new String[] { "<tr>" }, new String[] { "</tr>" }));
						if (chevalDep.toString().length() == 0)
							break;
						Participation participation = null;
						Integer num = null;
						float cote = 0f;
						int ncote = 0;
						boolean fin = false;
						for (int ix = 0; ix < td; ix++) {
							final String[] ss = filtreBalise(
									chevalDep.getString(new String[] { "<td", ">" }, new String[] { "</td>" }));
							if (ss == null || ss.length == 0) {
								ix = td;
								continue;
							}
							if (fin)
								try {
									cote += Float.parseFloat(ss[ss.length == 1 ? 0 : 1]);
									ncote++;
								} catch (final java.lang.NumberFormatException e) {
								}
							else {
								int ii = 0;
								for (; ii < noBalises.length; ii++)
									if (ix == noBalises[ii])
										break;
								switch (ii) {
									case 0: // n° de cheval
										try {
											num = Integer.valueOf(ss[0]);
											if (nos != null) {
												// course existante
												participation = course.getParticipation(num);
												nos.add(num);
											}
											if (participation == null)
												participation = new Participation(course, num);
											participation.setVersion(Integer.valueOf(1));
											if (participation.isNew())
												course.addParticipation(participation);
										} catch (final Exception e) {
											// cheval non partant (NP à la place
											// du numéro)
											ix = td;
										}
										break;
									case 1:// nom cheval, musique, parents,
											// récupération de l'ID du cheval
										final Cheval cheval = new Cheval();
										Integer idc = null;
										d = ss[0].indexOf('=', 10);
										if (d > 0) {
											f = ss[0].indexOf('"', d);
											try {
												idc = Integer.valueOf(ss[0].substring(d + 1, f));
												cheval.addId(idc.toString());
											} catch (final StringIndexOutOfBoundsException e) {
												ix = 12;
												// course non valide : <br>
												// suppression du
												// n° dans la liste
												if (nos != null)
													nos.remove(nos.size() - 1);
												break;
											}
										}
										d = ss[2].lastIndexOf('(');
										final String nomc = d < 0 ? ss[2].trim() : ss[2].substring(0, d).trim();
										cheval.setNom(nomc);
										if (cheval.getNom() == null) {
											ix = 12;
											// course non valide : <br>
											// suppression du
											// n° dans la liste
											if (nos != null)
												nos.remove(nos.size() - 1);
											break;
										}
										// format sexe et Age :
										// (F/5) ou (F5)
										if (d >= 0) {
											cheval.setType(TypeCheval.getTypeCheval(ss[2].charAt(d + 1)));
											f = ss[2].indexOf('/');
											if (f < 0)
												f = d + 1;
											try {
												final Integer ag = Integer
														.decode(ss[2].substring(f + 1, ss[2].length() - 1));
												if (ag > 100)
													cheval.setAnnee(null);
												else
													cheval.setAnnee(deb, ag);
											} catch (final Exception e1) {
											}
										}
										i = ss.length < 15 ? 0 : 1;
										cheval.setMusique(ss[6 + i].trim());
										d = ss[10 + i].indexOf('-');
										if (d > 0) {
											cheval.setPere(ss[10 + i].substring(0, d).trim());
											cheval.setMere(ss[10 + i].substring(d + 1).trim());
										}
										if (participation.getCheval() == null
												|| Tools.notContains(participation.getCheval().getCode(),
														cheval.getCode())//
												|| cheval.getId() != null && Tools
														.notContains(participation.getCheval().getId(), cheval.getId())//
										)
											participation.setCheval(makeParticipant(course, cheval));
										//
										break;
									case 2:// Corde
										if (ss[0].length() > 0)
											try {
												participation.setCorde(Integer.decode(ss[0]));
											} catch (final NumberFormatException e) {
											}
										break;
									case 3: // fers
										if (ss[0].length() > 0)
											participation.setTypeFer(TypeFer.getTypeFer(ss[0]));
										break;
									case 4:// jockey & entraineur
										int br = 0;
										Integer idj = null;
										String nomj = null;
										Integer ide = null;
										String nome = null;
										for (final String str : ss) {
											if (str.length() > 0 && str.charAt(0) == '/')
												continue;
											if (str.startsWith("a ")) {
												final int sta = str.indexOf('=', 10);
												if (sta < 0)
													continue;
												final int sto = str.indexOf('&', sta);
												if (br == 0)
													idj = Integer.valueOf(str.substring(sta + 1, sto));
												else
													ide = Integer.valueOf(str.substring(sta + 1, sto));
												continue;
											}
											if ("strong".equals(str))
												continue;
											if ("br/".equals(str)) {
												br++;
												continue;
											}
											if ("small".equals(str))
												continue;
											// reste les noms du jockey et de
											// l'entraineur
											if (br == 0)
												nomj = Statique.normaliseNom(str, Statique.JockEntr);
											else
												nome = Statique.normaliseNom(str, Statique.JockEntr);
										}
										if (nome == null || "".equals(nome))
											nome = nomj;
										final Entraineur ent = new Entraineur();
										ent.addHippodrome(participation.getCourse().getHippodrome());
										if (participation.getCheval() != null)
											ent.addCheval(participation.getCheval());
										ent.setNom(nome);
										ent.addId(ide == null ? null : ide.toString());
										if (participation.getEntraineur() == null
												|| Tools.notContains(participation.getEntraineur().getCode(),
														ent.getCode())//
												|| ent.getId() != null && Tools
														.notContains(participation.getEntraineur().getId(), ent.getId())//
										)
											participation.setEntraineur(makeParticipant(course, ent));
										//
										if (nomj == null || "".equals(nomj))
											nomj = nome;
										final Jockey jok = new Jockey();
										jok.addHippodrome(participation.getCourse().getHippodrome());
										if (participation.getCheval() != null)
											jok.addCheval(participation.getCheval());
										if (participation.getEntraineur() != null)
											jok.addEntraineur(participation.getEntraineur());
										//
										jok.setNom(nomj);
										jok.addId(idj == null ? null : idj.toString());
										if (participation.getJockey() == null
												|| Tools.notContains(participation.getJockey().getCode(), jok.getCode())//
												|| jok.getId() != null && Tools
														.notContains(participation.getJockey().getId(), jok.getId())//
										)
											participation.setJockey(makeParticipant(course, jok));
										break;
									case 5:// poids
										if (ss[0].length() > 3)
											participation.setPoids(Float.valueOf(
													Float.parseFloat(ss[0].replace("kg", "").replace(" ", ""))));
										break;
									case 6: // distance
										// if (ss[0].length() > 3)
										participation.setDistance(Integer.decode(ss[0].replace("m", "").trim()));
										break;
									case 7: // Val
										if (ss[0].length() > 1)
											try {
												participation.setVal(Integer.decode(ss[0]));
											} catch (final Exception e1) {
												// System.out.println(ss[0]);
											}
										break;
									case 8: // à 10h
										fin = true;
										break;
									default:
										break;
								}
							}
						}
						if (participation != null)
							if (participation.getCheval() == null)
								course.removeParticipation(participation);
							else if (ncote > 0)
								participation.setCote(Float.valueOf(cote / ncote));
					}
					if (nos != null)
						for (int ix = 0; ix < course.getParticipations().size(); ix++)
							if (!nos.contains(course.getParticipations().get(ix).getNumero())//
									|| course.getParticipations().get(ix).getCheval() == null)
								course.removeParticipation(ix--);
					course.setAges();
					/**
					 * traitement des chevaux à l'arrivée
					 */
					final String resultats = courses.getString(
							new String[] { "<a href=\"https://www.canalturf.com/resultats-PMU" }, new String[] { ">" },
							true);
					d = resultats.indexOf('"') + 1;
					f = resultats.indexOf('"', d);
					for (i = 0; i < 10; i++)
						try {
							pageResultXml = getPage(resultats.substring(d, f)).toStringEncoded();
							// page2File(pageResultXml, "canalTurfResult");
							break;
						} catch (final IOException e1) {
							if (i == 9)
								throw e1;
							Tools.sleep(10000);
						}
					// recherche les non partants, disqualifiés, ..
					final ArrayList<Integer> npa = new ArrayList<Integer>();
					final ArrayList<Integer> dis = new ArrayList<Integer>();
					final StringFinder npd = new StringFinder(new StringFinder(pageResultXml)
							.getString(new String[] { "<div class=\"well well-sm\">" }, new String[] { "</div>" }));
					while (true) {
						final String strong = npd.getString(new String[] { "<strong>" }, new String[] { "</strong>" });
						if (strong == null)
							break;
						if (strong.equals("Tous ont couru"))
							continue;
						if (strong.startsWith("Temps"))
							continue;
						int t = 0;
						if (strong.startsWith("Non-partant(s)"))
							t = 1;
						else if (strong.startsWith("Disqualifié(s)"))
							t = 2;
						else if (strong.startsWith("Distancé(s)"))
							t = 2;
						else if (strong.startsWith("Arrêté(s)"))
							t = 2;
						else if (strong.startsWith("Tombé(s)"))
							t = 2;
						else
							throw new ApplicationException(strong + " balise non reconnue");
						String np = npd.getString(new String[] { "</strong>" }, new String[] { "<" });
						if (np == null)
							np = npd.getSrc().substring(npd.getOffset());
						int o = 0;
						while (true) {
							int id = np.indexOf('-', o);
							if (id < 0)
								id = np.length();
							try {
								final Integer vv = Integer.valueOf(Integer.parseInt(np.substring(o, id).strip()));
								if (t == 1)
									npa.add(vv);
								else if (t == 2)
									dis.add(vv);
							} catch (final Exception e) {
								System.out.println(e.getMessage());
							}
							o = id + 1;
							if (id == np.length())
								break;
						}
					}
					nos = new ArrayList<Integer>();
					final StringFinder sfr = new StringFinder(new StringFinder(pageResultXml).getString(new String[] {
							"<table class=\"table table-striped table-condensed bord-all\">", "<tbody>" },
							new String[] { "<thead class=\"bg-dark\">" }));
					int place = 1;
					while (true) {
						/**
						 * pour chaque cheval à l'arrivée
						 */
						final StringFinder chevalAr = new StringFinder(
								sfr.getString(new String[] { "<tr>" }, new String[] { "</tr>" }));
						if (chevalAr.toString().length() == 0)
							break;
						Participation participation = null;
						for (int ix = 0; ix < 12; ix++) {
							final String[] ss = filtreBalise(
									chevalAr.getString(new String[] { "<td", ">" }, new String[] { "</td>" }));
							if (ss == null || ss.length == 0)
								ix = 12;
							switch (ix) {
								case 1:
									// numero cheval
									try {
										participation = course.getParticipation(Integer.valueOf(ss[0]));
									} catch (final NumberFormatException e) {
									}
									if (participation == null)
										ix = 12;
									else {
										nos.add(participation.getNumero());
										participation.setPlace(Integer.valueOf(place++));
									}
									break;
								case 2:
									// id cheval et nom
									// participation = null;
									// participation =
									// course.getParticipation(ss[1]);
									// if (participation == null)
									// ix = 12;
									// else
									// participation.setPlace(Integer.valueOf(place++));
									break;
								case 6: // temps
								case 7: // RedKm
									s = ss[0] == null ? "" : ss[0].trim().replace("''", "\"");
									d = s.indexOf('\''); // séparateur minutes
									int t = 0;
									if (d > 0) {
										t = Integer.parseInt(s.substring(0, d++)) * 60 * 100;
										f = s.indexOf('"', d); // centièmes
																// secondes
										if (f < 0)
											// pas de centième
											f = s.length();
										// minutes
										t += Integer.parseInt(s.substring(d, f)) * 100;
										if (f < s.length())
											try {
												t += Integer.parseInt(s.substring(f + 1));
											} catch (final NumberFormatException e) {
											}
										if (ix == 6)
											participation.setTemps(Integer.valueOf(t));
										else
											participation.setRedKm(Integer.valueOf(t));
									}
									// case 0: // place
									// case 1: // N° cheval
									// case 3: // fers
									// case 4: // jockey
									// case 5: // cote
								default:
									break;
							}
						}
					}
					if (place > 1) {
						// les résultats sont publiés
						//
						// cheveaux non partants
						for (i = 0; i < course.getParticipations().size(); i++)
							if (npa.contains(course.getParticipations().get(i).getNumero()))
								course.removeParticipation(i--);
						// cheveaux disqualifiés
						for (final Participation p : course.getParticipations())
							if (dis.contains(p.getNumero()))
								// le cheval est disqualifié
								p.setPlace(null);
						// cheveaux non placés
						for (final Participation p : course.getParticipations())
							if (!nos.contains(p.getNumero()))
								// le cheval n'est pas placé
								p.setPlace(100);
						course.setCourue(true);
						course.majElo();
						course.majGain();
					} else {
						for (final Participation p : course.getParticipations()) {
							p.setPlace(null);
							p.razEloGain();
						}
						course.setCourue(false);
					}
					if (course.isLock())
						course.save();
					else
						for (final Participation p : course.getParticipations())
							p.save();
					System.out.println(course);
				}
				for (final Course c : cs) {
					c.lock();
					c.getParticipations();
					c.delete();
				}
			}
			for (final Key k : colr) {
				final CollectionSet<Course> cs = Course.getCourses(deb, Integer.valueOf((Integer) k.get(0)));
				for (final Course c : cs) {
					c.lock();
					c.getParticipations();
					c.delete();
				}
			}
		} catch (final Exception e) {
			if (pageXml != null)
				page2File(pageXml, "canalTurf");
			if (pagePronoXml != null)
				page2File(pagePronoXml, "canalTurfProno");
			if (pageResultXml != null)
				page2File(pageResultXml, "canalTurfResult");
			throw e;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 10 nov. 2024 20:51:15
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param course
	 * @param participant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@SuppressWarnings("unused")
	private <T extends Participant> T makeParticipant(final Course course, final T participant)
			throws ApplicationException, IOException {
		// c'est un participant différent
		T p = participant.retrieve(course.getDateCourse());
		if (p == null || !p.isLock())
			// non trouvé ou aucune modification réalisée (ajout code et/ou Id)
			return p;
		if (mode == MOD_LIBRE) {
			// mode sans contrôle
			p.save();
			return p;
		}
		// Le participant est non null, il a été modifié ou créé
		// le joker * autorise toutes modifications pour une classe
		// donnée
		int ia = autorises.indexOf(new Autorise(p.getClass().getSimpleName(), "*", null));
		if (ia < 0)
			ia = autorises.indexOf(new Autorise(p.getClass().getSimpleName(), p.getCode(), p.getId()));
		if (p.isRetrieve()) {
			// trouvé dans la base
			if (p.isCodeModifié() && //
					p.isIdModifié() && //
					(ia < 0 || Tools.notEquals(autorises.get(ia).id, "2"))) {
				// le code et l'Id ont été modifié sans autorisation
				final StringOutputStream so = new StringOutputStream();
				final PrintStream ps = new PrintStream(so);
				for (final PrintStream pw : new PrintStream[] { System.out, w, ps })
					pw.printf("%s;%s;%s;%s;%s;%s;%s;Modification code et/ou id non autorisée :%s;%s%n", //
							Tools.dateToString(course.getDateCourse(), null), //
							course.getRc(), //
							course.getHippodrome().toString(), //
							p.getClass().getSimpleName(), //
							p.getNom(), //
							p.getCode(), //
							p.getId(), //
							participant.getCode(), //
							participant.getId());
				p = null;
				ps.close();
				if (mode == MOD_STOP)
					throw new ApplicationException(so.toString());
			} else
				// modification autorisée
				// ligne suivante juste pour break point
				ia = ia + 0;
		} // nouveau participant
		else if (ia < 0 || Tools.notEquals(autorises.get(ia).id, "1")) {
			// creation non autorisée
			if (false) {
				final StringOutputStream so = new StringOutputStream();
				final PrintStream ps = new PrintStream(so);
				for (final PrintStream pw : new PrintStream[] { System.out, w, ps })
					pw.printf("%s;%s;%s;%s;%s;%s;%s%n", //
							Tools.dateToString(course.getDateCourse(), null), //
							course.getRc(), //
							course.getHippodrome().toString(), //
							p.getClass().getSimpleName(), //
							p.getNom(), //
							p.getCode(), //
							p.getId());
				p = null;
				ps.close();
				if (mode == MOD_STOP)
					throw new ApplicationException(so.toString());
			}
		} else
			// creation autorisée
			// ligne suivante juste pour break point
			ia = ia + 0;
		if (p != null)
			p.save();
		return p;
	}
}
