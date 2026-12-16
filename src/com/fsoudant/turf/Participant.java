package com.fsoudant.turf;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;

import com.ipl.commun.Item;
import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Parser;
import com.ipl.tools.Tools;

public abstract class Participant extends ObjetPersistant {
	private static long t;
	private transient CollectionSet<Key> chevaux = null;
	private String code;
	private transient boolean codeModifié = false;
	private transient CollectionSet<Key> entraineurs = null;
	private transient CollectionSet<Key> hippodromes = null;
	private String id;
	private transient boolean idModifié = false;
	private transient CollectionSet<Key> jockeys = null;
	private String nom;
	private Long uid;

	public static <T extends Participant> void dedoublonage(final Class<T> cl) {
		// final Class<Jockey> cl = Jockey.class;
		PrintStream w = null;
		try {
			Statique.connect();
			w = new PrintStream(new FileOutputStream(
					Tools.getDossierParDefaut() + "/particip_" + cl.getSimpleName() + ".csv", false), true);
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select uid, code, id, nom?2 from ?1 ?3 order by uid asc;", new Object[] { cl.getSimpleName(), //
							cl == Cheval.class ? ", pere, mere, type_uid" : "", //
							cl == Cheval.class
									? " where code IN (SELECT code FROM cheval group by code having count(*) >1)"
									: "" },
					-1);
			for (int ix = 0; ix < ents.size(); ix++) {
				if (ix > 0 && ix % 100 == 0)
					System.out.printf("%.2f%n", (float) ix * 100 / ents.size());
				final Key k = ents.get(ix);
				final Participant p = cl.newInstance();
				p.setUID(k.get(0));
				p.setCode((String) k.get(1));
				p.setId((String) k.get(2));
				p.setNom((String) k.get(3));
				if (cl == Cheval.class) {
					((Cheval) p).setPere((String) k.get(4));
					((Cheval) p).setMere((String) k.get(5));
					if (k.get(6) != null)
						((Cheval) p).setType(Item.getItem(TypeCheval.class, ((Integer) k.get(6)).intValue()));
				}
				for (int iy = ix + 1; iy < ents.size(); iy++) {
					final Key k1 = ents.get(iy);
					final double s = cl == Cheval.class ? Tools.equals(p.getCode(), k1.get(1)) ? 1 : 0
							: new Similitude(p.getCode(), (String) k1.get(1)).getSimilitude();
					if (s > p.getLimite()) {
						final Participant p1 = cl.newInstance();
						p1.setUID(k1.get(0));
						p1.setCode((String) k1.get(1));
						p1.setId((String) k1.get(2));
						p1.setNom((String) k1.get(3));
						if (cl == Cheval.class) {
							((Cheval) p1).setPere((String) k1.get(4));
							((Cheval) p1).setMere((String) k1.get(5));
							if (k1.get(6) != null)
								((Cheval) p1).setType(Item.getItem(TypeCheval.class, ((Integer) k1.get(6)).intValue()));
						}
						final double sim = cl.cast(p).getSimilitude(cl.cast(p1));
						final boolean v = cl.cast(p).isIdentique(sim);
						if (v) {
							final double res = new Similitude(p.getCode(), p1.getCode()).getSimilitude();
							for (final PrintStream pw : new PrintStream[] { System.out, w })
								pw.printf("%s;%s;%s;%s;%.2f;%.2f%n", p, p1, p.getCode(), p1.getCode(), res, sim);
							if (true) {
								p.updateNom(p1.getNom());
								p.addCode(p1.getCode());
								p.addId(p1.getId());
								ObjetPersistant.execute("com.fsoudant.turf",
										"update ?1 set code='?2', id='?3', nom='?4' where uid=?5;", new Object[] {
												cl.getSimpleName(), p.getCode(), p.getId(), p.getNom(), p.getUID() },
										-1);
								ObjetPersistant.execute("com.fsoudant.turf",
										"update participation set ?1=?2  where ?1=?3;",
										new Object[] { cl.getSimpleName() + "_uid", p.getUID(), p1.getUID() }, -1);
								ObjetPersistant.execute("com.fsoudant.turf", "delete from ?1 where uid=?2;",
										new Object[] { cl.getSimpleName(), p1.getUID() }, -1);
								ents.remove(iy);
							}
							iy--;
						}
					}
				}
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

	public static <T extends Participant> void fauxFreres(final Class<T> cl) {
		try {
			final boolean test = false;
			ObjetPersistant.deconnect();
			Statique.connect();
			/**
			 * recherche des codes comportant au moins deux champs
			 */
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select uid,id,code,nom from ?1"
							// + " where code like ' % % '"
							+ " order by code asc;",
					new String[] { cl.getSimpleName() }, -1);
			final double limite = cl.newInstance().getLimite();
			Similitude sim = null;
			for (final Key ent : ents) {
				final String code = Statique.createCode((String) ent.get(3),
						cl == Cheval.class ? Statique.Cheval : Statique.JockEntr);
				final String[] cc = new Parser((String) ent.get(2), ' ').toArrayIgnoreVoid();
				final ArrayList<String> codes = new ArrayList<String>(cc.length);
				boolean modif = false;
				for (final String element : cc) {
					sim = new Similitude(code, element);
					if (sim.getSimilitude() > limite)
						// code compatible avec le code issus du nom
						// on le retient
						codes.add(element);
					else
						// on ne le retient pas
						modif = true;
				}
				if (!codes.contains(code)) {
					// le code issus du nom n'est pas inclus
					modif = true;
					codes.add(0, code);
				}
				if (modif) {
					final StringBuilder sb = new StringBuilder(" ");
					for (final String s : codes)
						sb.append(s).append(' ');
					System.out.printf("(%s) %s --> %s %.3f %d%n", ent.get(3), Arrays.toString(cc), sb.toString(),
							sim.getSimilitude(), ent.get(0));
					if (!test)
						ObjetPersistant.execute("com.fsoudant.turf", "update ?1 set code='?2' where uid=?3",
								new Object[] { cl.getSimpleName(), sb.toString(), (Long) ent.get(0) }, -1);
				}
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 31 oct. 2024 09:41:42
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param args
	 */
	public static void main(final String... args) {
		// fauxFreres(Cheval.class);
		// fauxFreres(Entraineur.class);
		// fauxFreres(Jockey.class);
		//
		// dedoublonage(Cheval.class);
		dedoublonage(Entraineur.class);
		dedoublonage(Jockey.class);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 févr. 2024 17:21:43
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	private static Long makeUID() {
		long uid = Tools.currentUtilDate(Tools.DATE_FULL).getTime();
		if (uid - t == 0) {
			Tools.sleep(1L);
			uid++;
		}
		return uid;
	}

	public Participant() {
		super();
	}

	public Participant(final String nom) throws IOException, ApplicationException {
		super();
		this.uid = makeUID();
		t = uid;
		setNom(nom);
	}

	public Participant(final String nom, final String id) throws IOException, ApplicationException {
		this(nom);
		this.id = id;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addCheval(final Cheval c) throws ApplicationException, IOException {
		if (c != null) {
			if (chevaux == null)
				chevaux = new CollectionSet<Key>();
			int idx = 0;
			for (; idx < chevaux.size(); idx++)
				if (chevaux.get(idx).get(0).equals(c.getUID())) {
					final Key k = chevaux.get(idx);
					k.set(1, Integer.valueOf(((Integer) k.get(1)).intValue() + 1));
					break;
				}
			if (idx == chevaux.size())
				chevaux.add(new Key(c.getUID(), Integer.valueOf(1)));
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addCheval(final String cheval) throws ApplicationException, IOException {
		final Cheval ch = new Cheval(cheval).retrieve(null);
		if (ch.isNew())
			ch.save();
		addCheval(ch);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 15 févr. 2024 15:18:25
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param code
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addCode(final String code) throws IOException, ApplicationException {
		if (code != null && code.length() > 0) {
			if (this.code == null)
				setCode(" ");
			for (final String cc : new Parser(code, ' ').toArrayIgnoreVoid()) {
				final StringBuilder sb = new StringBuilder(cc).append(' ');
				if (!this.code.contains(" " + sb))
					setCode(new StringBuilder(this.code).append(sb).toString());
			}
		}
	}

	/**
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addEntraineur(final Entraineur e) throws ApplicationException, IOException {
		if (e != null) {
			if (entraineurs == null)
				entraineurs = new CollectionSet<Key>();
			int idx = 0;
			for (; idx < entraineurs.size(); idx++)
				if (entraineurs.get(idx).get(0).equals(e.getUID())) {
					final Key k = entraineurs.get(idx);
					k.set(1, Integer.valueOf(((Integer) k.get(1)).intValue() + 1));
					break;
				}
			if (idx == entraineurs.size())
				entraineurs.add(new Key(e.getUID(), Integer.valueOf(1)));
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addEntraineur(final String nom) throws ApplicationException, IOException {
		final Entraineur en = new Entraineur(nom).retrieve(null);
		if (en != null) {
			if (en.isNew())
				en.save();
			addEntraineur(en);
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addHippodrome(final Hippodrome h) throws ApplicationException, IOException {
		if (h != null) {
			if (hippodromes == null)
				hippodromes = new CollectionSet<Key>();
			int idx = 0;
			for (; idx < hippodromes.size(); idx++)
				if (hippodromes.get(idx).get(0).equals(h.getUID())) {
					final Key k = hippodromes.get(idx);
					k.set(1, Integer.valueOf(((Integer) k.get(1)).intValue() + 1));
					break;
				}
			if (idx == hippodromes.size())
				hippodromes.add(new Key(h.getUID(), Integer.valueOf(1)));
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addHippodrome(final String hippodrome) throws ApplicationException, IOException {
		addHippodrome(Hippodrome.getHippodromeParNom(hippodrome));
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 15 févr. 2024 15:18:34
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param id
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addId(final String id) throws IOException, ApplicationException {
		if (id != null && id.length() > 0) {
			if (this.id == null)
				setId(" ");
			for (final String cc : new Parser(id, ' ').toArrayIgnoreVoid()) {
				final StringBuilder sb = new StringBuilder(cc).append(' ');
				if (!this.id.contains(" " + sb))
					setId(new StringBuilder(this.id).append(sb).toString());
			}
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 5 août 2024 20:03:59
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param s
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void addJockey(final String s) throws ApplicationException, IOException {
		final Jockey j = new Jockey(s).retrieve(null);
		if (j != null) {
			if (j.isNew())
				j.save();
			if (jockeys == null)
				jockeys = new CollectionSet<Key>();
			int idx = 0;
			for (; idx < jockeys.size(); idx++)
				if (jockeys.get(idx).get(0).equals(j.getUID())) {
					final Key k = jockeys.get(idx);
					k.set(1, Integer.valueOf(((Integer) k.get(1)).intValue() + 1));
					break;
				}
			if (idx == jockeys.size())
				jockeys.add(new Key(j.getUID(), Integer.valueOf(1)));
		}
	}

	@Override
	public boolean beforeSave() {
		if (uid == null)
			uid = makeUID();
		return true;
	}

	public String getCode() {
		return code;
	}

	public String getId() {
		return id;
	}

	/**
	 * Getter of nom.
	 *
	 * @Creation date: 23 d�c. 2021 16:50:11
	 * @uml.property name="nom"
	 * @author: fsoudant
	 * @return Returns the String.
	 */
	public String getNom() {
		return nom;
	}

	public abstract <T extends Participant> double getSimilitude(T participant)
			throws IOException, ApplicationException;

	@Override
	public Comparable<Long> getUID() {
		return uid;
	}

	@Override
	public String[] getUIDName() {
		return new String[] { "uid" };
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 14 sept. 2024 16:12:01
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void initCode() throws IOException, ApplicationException {
		setCode(" " + //
				Statique.createCode(getNom(), this instanceof Cheval ? Statique.Cheval : Statique.JockEntr) + //
				" ");
	}

	public void initFromWeb() {
		if (chevaux == null)
			chevaux = new CollectionSet<Key>();
		// if (entraineurs == null)
		// entraineurs = new CollectionSet<Key>();
		if (hippodromes == null)
			hippodromes = new CollectionSet<Key>();
		if (jockeys == null)
			jockeys = new CollectionSet<Key>();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 30 nov. 2024 20:50:47
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	public boolean isCodeModifié() {
		return codeModifié;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 oct. 2024 20:35:43
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param similarite
	 * @return
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public boolean isIdentique(final double similarite) throws IOException, ApplicationException {
		return similarite >= getSeuil();
	}

	public boolean isIdModifié() {
		return idModifié;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 13 févr. 2024 11:53:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param cl
	 * @param code
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@SuppressWarnings("unchecked")
	public <T extends Participant> CollectionSet<T> rechercheParCode() throws ApplicationException, IOException {
		final ArrayList<String> ents = prepareQuery();
		if (ents.size() == 0)
			return new CollectionSet<T>();
		final String[] attrs = new String[ents.size()];
		final String[] values = new String[ents.size()];
		final String[] conditions = new String[ents.size()];
		final String[] liens = new String[ents.size() - 1];
		for (int idx = 0; idx < ents.size(); idx++) {
			attrs[idx] = "code";
			values[idx] = ents.get(idx);
			conditions[idx] = this.getClass() == Cheval.class ? "like" : "=";
			if (idx < ents.size() - 1)
				liens[idx] = "or";
		}
		return ObjetPersistant.retrieveWhere((Class<T>) getClass(), attrs, values, conditions, liens, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 févr. 2024 19:03:15
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param cl
	 * @param id
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@SuppressWarnings("unchecked")
	public <T extends Participant> CollectionSet<T> rechercheParId() throws ApplicationException, IOException {
		// Attention id startsWith et endsWith ' '
		return ObjetPersistant.retrieveWhere((Class<T>) this.getClass(), "where id like '%?1%'", new String[] { id },
				-1);
	}

	/**
	 * Recherche un Participant par son ID et son code. Le couple ID et Code est
	 * unique, Il ne peut y avoir que 0 ou 1 objet correspondant
	 *
	 * @Creation date: 13 févr. 2024 11:53:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param cl
	 * @param code
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@SuppressWarnings("unused")
	public <T extends Participant> T rechercheParIdEtCode() throws ApplicationException, IOException {
		if (code == null || code.trim().length() == 0)
			throw new ApplicationException("Le code ne peut pas être null");
		if (id == null || id.trim().length() == 0)
			throw new ApplicationException("L'ID ne peut pas être null");
		@SuppressWarnings("unchecked")
		// Attention code et id startWith et endsWith ' '
		final CollectionSet<T> col = ObjetPersistant.retrieveWhere((Class<T>) this.getClass(),
				"where id like '%?1%' and code like '%?2%'", new String[] { id, code }, -1);
		if (col.size() > 1)
			if (true) {
				System.out.println(col.size() + " " + getClass().getSimpleName() + "s trouvés pour l'id=" + id
						+ " et le code=" + code);
				while (col.size() > 1) {
					col.get(0).updateNom(col.get(1).getNom());
					col.get(0).addCode(col.get(1).getCode());
					col.get(0).addId(col.get(1).getId());
					ObjetPersistant.execute("com.fsoudant.turf",
							"update ?1 set code='?2', id='?3', nom='?4' where uid=?5;",
							new Object[] { getClass().getSimpleName(), col.get(0).getCode(), col.get(0).getId(),
									col.get(0).getNom(), col.get(0).getUID() },
							-1);
					ObjetPersistant.execute(
							"com.fsoudant.turf", "update participation set ?1=?2  where ?1=?3;", new Object[] {
									getClass().getSimpleName() + "_uid", col.get(0).getUID(), col.get(1).getUID() },
							-1);
					ObjetPersistant.execute("com.fsoudant.turf", "delete from ?1 where uid=?2;",
							new Object[] { getClass().getSimpleName(), col.get(1).getUID() }, -1);
					col.remove(1);
				}
			} else
				throw new ApplicationException(col.size() + " " + getClass().getSimpleName() + "s trouvés pour l'id="
						+ id + " et le code=" + code);
		return col.size() == 0 ? null : col.get(0);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 févr. 2024 17:30:57
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param code
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void removeCode(String code) throws IOException, ApplicationException {
		if (this.code != null && code != null && code.length() > 0) {
			if (code.charAt(0) != ' ')
				code = " " + code;
			if (code.charAt(code.length() - 1) != ' ')
				code = code + " ";
			final int ix = this.code.indexOf(code);
			if (ix >= 0) {
				lock();
				final String x = this.code;
				this.code = x.substring(0, ix) + x.substring(ix + code.length() - 1);
				if (" ".equals(this.code))
					this.code = "";
			}
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 21 févr. 2024 17:30:57
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param id
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void removeId(String id) throws IOException, ApplicationException {
		if (this.id != null && id != null && id.length() > 0) {
			if (id.charAt(0) != ' ')
				id = " " + id;
			if (id.charAt(id.length() - 1) != ' ')
				id = id + " ";
			final int ix = this.id.indexOf(id);
			if (ix >= 0) {
				lock();
				final String x = this.id;
				this.id = x.substring(0, ix) + x.substring(ix + id.length() - 1);
				if (" ".equals(this.id))
					this.id = "";
			}
		}
	}

	/**
	 * Cette methode permet de rechercher un Participant par son ID, le cas
	 * échéant par son code
	 *
	 * @Creation date: 13 févr. 2024 10:32:04
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <V>
	 * @param byCode
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@SuppressWarnings("unchecked")
	public <T extends Participant> T retrieve(final java.sql.Date date) throws ApplicationException, IOException {
		if (this.getNom() == null)
			return null;
		/**
		 * on recherche par l'ID et le code<br>
		 * l'ID et le Code forment un identifiant unique pour un Participant. La
		 * méthode rechercheParIdEtCode retourne 0 (null) ou 1 participant.
		 */
		T participant = null;
		if (this.getId() != null && this.getId().length() > 0) {
			participant = (T) rechercheParIdEtCode();
			if (participant != null)
				return participant;
		}
		/**
		 * Le participant n'a pas été trouvé. Il s'agit d'un nouveau
		 * participant. On essaie de trouvé un participant ayant les mêmes
		 * caractéristiques (présence de nombreux doublons sur le site
		 * CanalTurf)
		 */
		if (this.getId() != null && this.getId().length() > 0)
			try {
				participant = (T) new com.fsoudant.turf.html.ParticipantHtml().makeFromWeb(this.getClass(),
						this.getId().trim(), date);
			} catch (final ApplicationException e) {
				throw e;
			} catch (final IOException e) {
				throw e;
			} catch (final Exception e) {
				throw Tools.toApplicationException(e);
			}
		if (participant != null && Tools.equals(participant.getCode(), this.getCode())) {
			// cas normal : le participant sur le site WEB correspond à this
			for (final Key k : this.getHippodromes()) {
				final Hippodrome p = new Hippodrome().retrieveSelf((Long) k.get(0));
				for (int i = 0; i < ((Integer) k.get(1)).intValue(); i++)
					participant.addHippodrome(p);
			}
			for (final Key k : this.getChevaux()) {
				final Cheval p = new Cheval().retrieveSelf((Long) k.get(0));
				for (int i = 0; i < ((Integer) k.get(1)).intValue(); i++)
					participant.addCheval(p);
			}
			for (final Key k : this.getEntraineurs()) {
				final Entraineur p = new Entraineur().retrieveSelf((Long) k.get(0));
				for (int i = 0; i < ((Integer) k.get(1)).intValue(); i++)
					participant.addEntraineur(p);
			}
		} else
			// il s'agit vraissemblablement d'un ancien participant dont l'ID a
			// été réattribué à un autre participant
			//
			participant = (T) this;
		/**
		 * recherche du participant par son Id puis filtrage par la similitude
		 * des codes
		 */
		if (participant.getId() != null && participant.getId().length() > 0) {
			final T p = participant.getBest((CollectionSet<T>) participant.rechercheParId());
			if (p != null)
				return p;
		}
		/**
		 * recherche du participant par son code
		 */
		if (participant.getCode() != null && participant.getCode().length() > 0) {
			final T p = participant.getBest((CollectionSet<T>) participant.rechercheParCode());
			if (p != null)
				return p;
		}
		return participant;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 31 oct. 2024 20:17:11
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param code
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void setCode(final String code) throws IOException, ApplicationException {
		if (Tools.notEquals(this.code, code)) {
			lock();
			codeModifié = true;
			this.code = code;
		}
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 11 oct. 2024 21:58:39
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param id
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void setId(String id) throws IOException, ApplicationException {
		if (id != null) {
			if (id.length() > 0 && id.charAt(0) != ' ')
				id = " " + id;
			if (id.charAt(id.length() - 1) != ' ')
				id += " ";
		}
		if (Tools.notEquals(this.id, id)) {
			lock();
			if (this.id != null)
				this.idModifié = true;
			this.id = id;
		}
	}

	/**
	 * Setter of nom.
	 *
	 * @Creation date: 23 d�c. 2021 16:50:11
	 * @uml.property name="nom"
	 * @author: fsoudant
	 * @param nom The nom to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setNom(String nom) throws IOException, ApplicationException {
		nom = Statique.normaliseNom(nom, this instanceof Cheval ? Statique.Cheval : Statique.JockEntr);
		if (Tools.notEquals(this.nom, nom)) {
			lock();
			this.nom = nom;
			if (this.isNew())
				initCode();
		}
	}

	@Override
	public void setUID(final Object unUID) throws ApplicationException {
		uid = (Long) unUID;
	}

	@Override
	public String toString() {
		return new StringBuilder(nom).append(' ').append(id).toString();
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 13 oct. 2024 10:45:00
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public void updateNom(final String nom) throws IOException, ApplicationException {
		if (nom == null)
			return;
		if (this.getNom() == null || this.getNom().length() < nom.length())
			this.setNom(nom);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 30 avr. 2024 14:24:42
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param avec
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	private <T extends Participant> CollectionSet<Key> getCoParticipants(final Class<T> avec)
			throws ApplicationException, IOException {
		return ObjetPersistant.execute("com.fsoudant.turf",
				"select ?1_uid,count(?1_uid) from participation where ?2_uid=?3 group by ?1_uid;",
				new Object[] { avec.getSimpleName(), this.getClass().getSimpleName(), this.getUID() }, -1);
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 24 oct. 2024 18:38:52
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param c
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected <T extends Participant> T getBest(final CollectionSet<T> c) throws ApplicationException, IOException {
		double max = 0;
		int idx = 0;
		for (int i = 0; i < c.size(); i++) {
			final double v;
			if (this.isNew() && getId() == null)
				// on recherche uniquement la similitude des codes
				v = new Similitude(this.getCode(), c.get(i).getCode()).getSimilitude();
			else
				v = this.getSimilitude(c.get(i));
			if (v > max) {
				max = v;
				idx = i;
			}
		}
		if (isIdentique(max)) {
			if (c.get(idx).getNom().length() < this.getNom().length())
				c.get(idx).setNom(this.getNom());
			c.get(idx).addId(this.getId());
			c.get(idx).addCode(this.getCode());
			return c.get(idx);
		}
		return null;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 28 avr. 2024 18:14:25
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected CollectionSet<Key> getChevaux() throws ApplicationException, IOException {
		if (chevaux == null)
			chevaux = getCoParticipants(Cheval.class);
		return chevaux;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 28 avr. 2024 18:14:25
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected CollectionSet<Key> getEntraineurs() throws ApplicationException, IOException {
		if (entraineurs == null)
			entraineurs = getCoParticipants(Entraineur.class);
		return entraineurs;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 30 avr. 2024 14:24:42
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param avec
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected <T extends Participant> CollectionSet<Key> getHippodromes() throws ApplicationException, IOException {
		if (hippodromes == null)
			hippodromes = ObjetPersistant.execute("com.fsoudant.turf",
					"select hippodrome_uid,count(hippodrome_uid) from course join participation on "//
							+ "participation.course_dateCourse =course.dateCourse AND "//
							+ "participation.course_rc = course.rc "//
							+ "where participation.?1_uid=?2 group by hippodrome_uid;",
					new Object[] { this.getClass().getSimpleName(), this.getUID() }, -1);
		return hippodromes;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 28 avr. 2024 18:14:25
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected CollectionSet<Key> getJockeys() throws ApplicationException, IOException {
		if (jockeys == null)
			jockeys = getCoParticipants(Jockey.class);
		return jockeys;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 6 oct. 2024 17:25:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	protected abstract double getLimite();

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 6 oct. 2024 17:25:33
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	protected abstract double getSeuil();

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 18 févr. 2024 13:01:02
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param code
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	protected ArrayList<String> prepareQuery() throws ApplicationException, IOException {
		String[] codes = new Parser(code.trim(), '-').toArrayIgnoreVoid();
		// int i = 0;
		// for (; i < codes.length; i++)
		// if (codes[i].length() > MINQUERYLEN)
		// break;
		final ArrayList<String> ret = new ArrayList<String>();
		for (int passe = 0; passe < 2; passe++) {
			/**
			 * lors de la passe=0, on récupère chaque début de code<br>
			 * lors de la passe=1, si la longeur du code est >l, on récupère
			 * chaque début de code<br>
			 * sinon, on récupère les l caractères (on supose que c'est un
			 * prénom composé ou un sigle (Sarl,Eal))
			 **/
			if (passe == 1) {
				// deuxième passe
				final int l = ret.size() == 0 ? 4 : 2;
				final ArrayList<String> cs = new ArrayList<String>();
				for (final String cod : codes)
					if (cod.length() == 1 || cod.length() > l)
						cs.add(cod);
					else
						for (int i = 0; i < cod.length(); i++)
							cs.add(String.valueOf(cod.charAt(i)));
				if (cs.size() == codes.length)
					// l'ArrayList a la même taille que codes : il n'y a pas
					// d'éléments de taille <=2
					// pas de passe 1
					continue;
				//
				cs.sort(String::compareTo);
				codes = cs.toArray(new String[cs.size()]);
			}
			final StringBuilder s = new StringBuilder("% ");
			for (final String cod : codes)
				s.append(cod.charAt(0)).append('%');
			s.append(" %");
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select code from ?1 where code like '?2' order by code;",
					new String[] { getClass().getSimpleName(), s.toString() }, -1);
			for (final Key ent : ents) {
				final Similitude sim = new Similitude(code, (String) ent.get(0));
				if (sim.getSimilitude() > getLimite()) {
					final String c = (String) ent.get(0);
					if (!ret.contains(c))
						// if (tt)
						// System.out.println("bips");
						ret.add(c);
				}
			}
		}
		return ret;
	}
}