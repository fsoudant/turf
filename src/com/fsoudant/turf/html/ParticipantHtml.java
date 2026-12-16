package com.fsoudant.turf.html;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.MalformedURLException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fsoudant.turf.Cheval;
import com.fsoudant.turf.Entraineur;
import com.fsoudant.turf.Jockey;
import com.fsoudant.turf.Statique;
import com.fsoudant.turf.TypeCheval;
import com.ipl.html.SecureHtml;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Parser;
import com.ipl.tools.StringFinder;
import com.ipl.tools.Tools;

public class ParticipantHtml extends SecureHtml {
	public static void main(final String... args) {
		final Class<Jockey> cl = Jockey.class;
		PrintWriter w = null;
		try {
			Statique.connect();
			w = new PrintWriter(new BufferedWriter(
					new OutputStreamWriter(new FileOutputStream(Tools.getDossierParDefaut() + "/particip.txt", true))),
					true);
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select uid from ?1 order by uid asc;", new Object[] { cl.getSimpleName() }, -1);
			for (int ix = ents.size() >>> 1; ix < ents.size(); ix++) {
				if (ix > 0 && ix % 100 == 0)
					System.out.printf("%.2f%n", (float) ix * 100 / ents.size());
				final com.fsoudant.turf.Participant j = cl.getDeclaredConstructor().newInstance()
						.retrieveSelf(ents.get(ix).get(0));
				final String saveCode = j.getCode();
				j.initCode();
				j.unlock();
				final String ids = j.getId();
				for (final String id : new Parser(ids, ' ').toArrayIgnoreVoid()) {
					final com.fsoudant.turf.Participant p = new ParticipantHtml().makeFromWeb(cl, id, null);
					final double sim = j.getSimilitude(p);
					final boolean v = j.isIdentique(sim);
					if (v) {
						final boolean l = j.isLock();
						j.addCode(p.getCode());
						j.setLock(l);
					} else
						j.removeId(id);
				}
				if (Tools.notEquals(saveCode, j.getCode()))
					j.lock();
				if (j.isLock())
					if (j.getId() == null//
							|| j.getId().length() < 3//
							|| j.getCode() == null //
							|| j.getCode().length() < 3)
						// j.unlock();
						// w.printf("%d;%s;%s%n", j.getUID(), j.getNom(), ids);
						for (final String id : new Parser(ids, ' ').toArrayIgnoreVoid()) {
							final com.fsoudant.turf.Participant p = new ParticipantHtml().makeFromWeb(cl, id, null);
							if (p != null) {
								j.setCode(null);
								j.setNom(p.getNom());
								j.initCode();
								j.setId(p.getId());
								j.save();
								break;
							}
						}
					else
						j.save();
			}
		} catch (final Exception e) {
			e.printStackTrace();
		} finally {
			if (w != null) {
				w.flush();
				w.close();
			}
		}
		ObjetPersistant.deconnect();
	}

	public ParticipantHtml()
			throws KeyManagementException, NoSuchAlgorithmException, KeyStoreException, MalformedURLException {
		super();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 19 mars 2024 14:54:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param participant
	 * @return true : retrouvé sur le site web <br>
	 *         false : non retrouvé sur le site web
	 * @throws ApplicationException
	 * @throws IOException
	 * @throws Exception
	 */
	public <T extends com.fsoudant.turf.Participant> T makeFromWeb(final Class<T> classe, final String id,
			final java.sql.Date date) throws ApplicationException, IOException {
		final boolean isCheval = classe == Cheval.class;
		final boolean isEntraineur = classe == Entraineur.class;
		T participant = null;
		String pageXml = null;
		int i;
		/**
		 *
		 */
		try {
			for (i = 0; i < 10; i++)
				try {
					pageXml = this.getPage(new StringBuilder("https://www.canalturf.com/courses_fiche_").append(//
							isCheval ? "cheval.php?idcheval=" : //
									isEntraineur ? "entraineur.php?identraineur=" : //
											"jockey.php?idjockey=")
							.append(id).append(date == null ? "" : "&date=" + Tools.dateToString(date, "yyyy-MM-dd"))
							.toString()).toStringEncoded();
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
			final StringFinder sf = new StringFinder(pageXml);
			String s = sf.getString(new String[] { "<title>" }, new String[] { " - " });
			if (s == null || s.length() == 0)
				return null;
			final Pattern p = Pattern.compile("<.*>");
			while (true) {
				final Matcher matcher = p.matcher(s);
				if (matcher.find())
					s = new StringBuilder(s).delete(matcher.start(), matcher.end()).toString();
				else
					break;
			}
			participant = classe.getDeclaredConstructor().newInstance();
			participant.setNom(s);
			participant.setId(id);
			/**
			 * seulement pour les chevaux
			 */
			participant.initFromWeb();
			if (isCheval) {
				final StringFinder data = new StringFinder(
						sf.getString(new String[] { "<table class=\"table table-striped table-condensed bord-all\">" }, //
								new String[] { "</table>" }));
				while (true) {
					final String label = data.getString(new String[] { "<td>" }, new String[] { "</td>" });
					if (label == null)
						break;
					final String donnee = data.getString(new String[] { "<td>" }, new String[] { "</td>" });
					if ("Sexe/Age : ".equals(label)) {
						if (donnee != null && donnee.length() > 0)
							((Cheval) participant).setType(TypeCheval.getTypeCheval(donnee.charAt(0)));
					} else if ("P&egrave;re : ".equals(label))
						((Cheval) participant).setPere(donnee);
					else if ("M&egrave;re : ".equals(label))
						((Cheval) participant).setMere(donnee);
					else if ("Entraineur : ".equals(label))
						participant.addEntraineur(donnee);
					// else if ("Robe : ".equals(label)) {}
					// else if ("Eleveur : ".equals(label)) {}
					// else if ("P&egrave;re de M&egrave;re : ".equals(label))
					// {}
					// else if ("Propri&eacute;taire : ".equals(label)) {}
				}
			}
			final StringFinder table = new StringFinder(sf.getString(new String[] { new StringBuilder("<h2>").append(//
					isCheval ? "Dernières performances PMU" : //
							isEntraineur ? "Ses derniers engagements" : //
									"Ses dernières montes")
					.append("</h2>").toString(), "<table class=\"table table-striped table-condensed bord-all\">" }, //
					new String[] { "</table>" }));
			if (table.getSrc() != null || table.getSrc().length() == 0)
				while (true) {
					final StringFinder tr = new StringFinder(
							table.getString(new String[] { "<tr>" }, new String[] { "</tr>" }));
					if (tr.getSrc() == null || tr.getSrc().length() == 0)
						break;
					for (int j = 0; j < 3; j++) {
						final String td = tr.getString(new String[] { "<td>" }, new String[] { "</td>" });
						if (j == 2) {
							// récup du cheval
							if (!isCheval) {
								s = new StringFinder(td).getString(new String[] { "<strong>" },
										new String[] { "</strong>" });
								participant.addCheval(s);
							}
							if (isCheval || isEntraineur) {
								// récup du jockey
								s = new StringFinder(td).getString(new String[] { "</strong> (" },
										new String[] { ") -" });
								participant.addJockey(s);
							}
							// récup de l'hippodrome
							s = new StringFinder(td).getString(new String[] { "br />" }, new String[] { " - " });
							participant.addHippodrome(s);
						}
					}
				}
		} catch (final Exception e) {
			if (pageXml != null)
				page2File(pageXml, "participant");
			throw Tools.toApplicationException(e);
		}
		return participant;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 19 mars 2024 14:54:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param participant
	 * @return true : retrouvé sur le site web <br>
	 *         false : non retrouvé sur le site web
	 * @throws ApplicationException
	 * @throws IOException
	 * @throws Exception
	 */
	public <T extends com.fsoudant.turf.Participant> boolean makeFromWeb(final T participant)
			throws ApplicationException, IOException {
		if (participant.getId() == null)
			return false;
		final boolean isCheval = participant instanceof Cheval;
		final boolean isEntraineur = participant instanceof Entraineur;
		String pageXml = null;
		int i;
		/**
		 *
		 */
		try {
			for (final String id : new Parser(participant.getId(), ' ').toArrayIgnoreVoid()) {
				for (i = 0; i < 10; i++)
					try {
						pageXml = this.getPage(new StringBuilder("https://www.canalturf.com/courses_fiche_").append(//
								isCheval ? "cheval.php?idcheval=" : //
										isEntraineur ? "entraineur.php?identraineur=" : //
												"jockey.php?idjockey=")
								.append(id).toString()).toStringEncoded();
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
				final StringFinder sf = new StringFinder(pageXml);
				String s = sf.getString(new String[] { "<title>" }, new String[] { " - " });
				if (s == null || s.length() == 0)
					return false;
				final String code = com.fsoudant.turf.Participant
						.createCode(Statique.normaliseNom(s, isCheval ? Statique.Cheval : Statique.JockEntr)//
								, isChevalnom, isCheval ? Statique.Cheval : Statique.JockEntr);
				if (participant.getCode() != null && participant.codeIncompatible(code)) {
					/**
					 * soit le nom à faiblement évolué -> ajout du code <br>
					 * soit le nom à fortement évolué -> nouveau participant
					 */
					if (!com.fsoudant.turf.Participant.similaire(participant.getNom(),
							Statique.normaliseNom(s, isCheval ? Statique.Cheval : Statique.JockEntr), false, true))
						/**
						 * le nom est fortement différent -> nouveau participant
						 */
						// System.out.println(com.fsoudant.turf.Participant.similarite(participant.getNom(),
						// Statique.normaliseNom(s, !(participant instanceof
						// Cheval))));
						return false;
					/**
					 * le nom à faiblement évolué<br>
					 * recherche dans la base de donnée de l'objet
					 * correspondant<br>
					 * ajout du code du participant dans celui-ci
					 */
					@SuppressWarnings("unchecked")
					final T nouveau = (T) participant.getClass().newInstance();
					nouveau.setNom(s);
					nouveau.setId(participant.getId());
					final String savCode = participant.getCode();
					participant.copy(nouveau.retrieve());
					participant.addCode(savCode);
				}
				participant.setNom(s);
				if (participant.getEnCours() != null)
					participant.addHistorique(participant.getEnCours());
				/**
				 * seulement pour les chevaux
				 */
				if (isCheval) {
					final StringFinder data = new StringFinder(sf.getString(
							new String[] { "<table class=\"table table-striped table-condensed bord-all\">" }, //
							new String[] { "</table>" }));
					while (true) {
						final String label = data.getString(new String[] { "<td>" }, new String[] { "</td>" });
						if (label == null)
							break;
						final String donnee = data.getString(new String[] { "<td>" }, new String[] { "</td>" });
						if ("Sexe/Age : ".equals(label)) {
							if (donnee != null && donnee.length() > 0)
								((Cheval) participant).setType(TypeCheval.getTypeCheval(donnee.charAt(0)));
						} else if ("P&egrave;re : ".equals(label))
							((Cheval) participant).setPere(donnee);
						else if ("Robe : ".equals(label)) {
						} else if ("M&egrave;re : ".equals(label))
							((Cheval) participant).setMere(donnee);
						else if ("P&egrave;re de M&egrave;re : ".equals(label)) {
						} else if ("Propri&eacute;taire : ".equals(label)) {
						} else if ("Entraineur : ".equals(label)) {
						} else if ("Eleveur : ".equals(label)) {
						}
					}
				}
				final StringFinder table = new StringFinder(
						sf.getString(new String[] { new StringBuilder("<h2>").append(//
								isCheval ? "Dernières performances PMU" : //
										isEntraineur ? "Ses derniers engagements" : //
												"Ses dernières montes")
								.append("</h2>").toString(),
								"<table class=\"table table-striped table-condensed bord-all\">" }, //
								new String[] { "</table>" }));
				if (table.getSrc() != null || table.getSrc().length() == 0)
					while (true) {
						final StringFinder tr = new StringFinder(
								table.getString(new String[] { "<tr>" }, new String[] { "</tr>" }));
						if (tr.getSrc() == null || tr.getSrc().length() == 0)
							break;
						final Historique h = new Historique();
						for (int j = 0; j < 3; j++) {
							final String td = tr.getString(new String[] { "<td>" }, new String[] { "</td>" });
							if (j == 1)
								h.setDate(Tools.utilToSqlDate(Tools.stringToDate(td, "dd/MM/yyyy")));
							else if (j == 2) {
								// if (!isCheval) {
								// récup du cheval
								s = new StringFinder(td).getString(new String[] { "<strong>" },
										new String[] { "</strong>" });
								h.setCheval(s);
								// }
								// récup de l'hippodrome
								s = new StringFinder(td).getString(new String[] { "br />" }, new String[] { " - " });
								h.setHippodrome(s);
							}
						}
						participant.addHistorique(h);
					}
			}
		} catch (final Exception e) {
			if (pageXml != null)
				page2File(pageXml, "participant");
			throw Tools.toApplicationException(e);
		}
		return true;
	}
}
