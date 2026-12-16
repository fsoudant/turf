/**
 *
 */
package com.fsoudant.turf;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;

import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Parser;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 23 déc. 2021
 */
public class Hippodrome extends ObjetPersistant {
	private static long t;
	private String code;
	private String nom;
	private Long uid;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 oct. 2024 21:13:49
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param cl
	 */
	public static void dedoublonage() {
		PrintStream w = null;
		try {
			Statique.connect();
			w = new PrintStream(new FileOutputStream(Tools.getDossierParDefaut() + "/particip_hippodrome.csv", false),
					true);
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select uid, nom, code from hippodrome order by uid asc;", new Object[] {}, -1);
			for (int ix = 0; ix < ents.size(); ix++) {
				if (ix > 0 && ix % 100 == 0)
					System.out.printf("%.2f%n", (float) ix * 100 / ents.size());
				final Key k = ents.get(ix);
				final Hippodrome hippo = new Hippodrome().retrieveSelf(k.get(0));
				hippo.setNom((String) k.get(1));
				hippo.save();
				final boolean mode = true;
				if (mode) {
					final String[] codes = new Parser(hippo.getCode(), ' ').toArrayIgnoreVoid();
					for (int iy = ix + 1; iy < ents.size(); iy++) {
						final Key k1 = ents.get(iy);
						final String[] cods = new Parser((String) k1.get(2), ' ').toArrayIgnoreVoid();
						boolean ok = false;
						for (int i = 0; !ok && i < codes.length; i++)
							for (int j = 0; !ok && j < cods.length; j++)
								ok = Tools.equals(codes[i], cods[j]);
						if (ok) {
							ObjetPersistant.execute("com.fsoudant.turf",
									"update course set hippodrome_uid=?1 where hippodrome_uid=?2;",
									new Object[] { hippo.getUID(), k1.get(0) }, -1);
							ObjetPersistant.execute("com.fsoudant.turf", "delete from hippodrome where uid=?1;",
									new Object[] { k1.get(0) }, -1);
							ents.remove(iy);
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

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 23 oct. 2024 21:13:40
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param nom
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public static Hippodrome getHippodromeParNom(final String nom) throws ApplicationException, IOException {
		// Attention code et id startWith et endsWith ' '
		final CollectionSet<Hippodrome> c = ObjetPersistant.retrieveWhere(Hippodrome.class, "where code like '%?1%'",
				new String[] { " " + Statique.createCode(//
						Statique.normaliseNom(nom, Statique.Hippodrome), //
						Statique.Hippodrome) + " " },
				-1);
		return c.size() == 0 ? null : c.get(0);
	}

	public static void main(final String... args) {
		dedoublonage();
	}

	public Hippodrome() {
		super();
	}

	/**
	 * @param nom
	 * @throws InterruptedException
	 * @throws IOException
	 * @throws ApplicationException
	 */
	public Hippodrome(final String nom) throws InterruptedException, IOException, ApplicationException {
		super();
		long uid = Tools.currentUtilDate(Tools.DATE_FULL).getTime();
		if (uid - t == 0) {
			Thread.sleep(1L);
			uid++;
		}
		this.uid = uid;
		setNom(nom);
		t = uid;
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
	 * Insert the method's description here.
	 *
	 * @Creation date: 25 oct. 2024 20:10:58
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @return
	 */
	public String getCode() {
		return code;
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

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUID()
	 * @uml.property name="x"
	 */
	@Override
	public Long getUID() {
		return uid;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#getUIDName()
	 * @uml.property name="x"
	 */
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
				Statique.createCode(getNom(), Statique.Hippodrome) + //
				" ");
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 25 oct. 2024 20:11:02
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param code
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setCode(final String code) throws IOException, ApplicationException {
		if (Tools.notEquals(this.code, code)) {
			lock();
			this.code = code;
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
		nom = Statique.normaliseNom(nom, Statique.Hippodrome);
		if (Tools.notEquals(this.nom, nom)) {
			lock();
			this.nom = nom;
			if (this.isNew())
				initCode();
		}
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#setUID(java.lang.Object)
	 * @uml.property name="x"
	 */
	@Override
	public void setUID(final Object unUID) throws ApplicationException {
		uid = (Long) unUID;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.ipl.persistanceClient.ObjetPersistant#toString()
	 * @uml.property name="x"
	 */
	@Override
	public String toString() {
		return nom;
	}
}
