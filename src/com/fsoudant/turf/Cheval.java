/**
 *
 */
package com.fsoudant.turf;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;

import com.ipl.persistanceClient.ObjetPersistant;
import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 23 déc. 2021
 */
public class Cheval extends Participant {
	private Integer annee;
	private String mere;
	private String musique;
	private String pere;
	// private int score;
	private TypeCheval type;

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 oct. 2024 17:58:56
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param args
	 */
	public static void main(final String... args) {
		try {
			Statique.connect();
			final CollectionSet<Key> ents = ObjetPersistant.execute("com.fsoudant.turf",
					"select uid from ?1 order by uid asc;", new Object[] { Cheval.class.getSimpleName() }, -1);
			for (int ix = 0; ix < ents.size(); ix++) {
				final Cheval cheval = new Cheval().retrieveSelf((Long) ents.get(ix).get(0));
				cheval.initCode();
				if (cheval.isLock())
					cheval.save();
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
		ObjetPersistant.deconnect();
	}

	public Cheval() {
		super();
	}

	public Cheval(final String nom) throws IOException, ApplicationException {
		super(nom);
	}

	public Cheval(final String nom, final String id) throws InterruptedException, IOException, ApplicationException {
		super(nom, id);
	}

	/**
	 * Getter of annee.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="annee"
	 * @author: fsoudant
	 * @return Returns the Integer.
	 */
	public Integer getAnnee() {
		return annee;
	}

	/**
	 * Getter of mere.
	 *
	 * @Creation date: 25 d�c. 2021 19:38:59
	 * @uml.property name="mere"
	 * @author: fsoudant
	 * @return Returns the String.
	 */
	public String getMere() {
		return mere;
	}

	/**
	 * Getter of musique.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="musique"
	 * @author: fsoudant
	 * @return Returns the String.
	 */
	public String getMusique() {
		return musique;
	}

	/**
	 * Getter of pere.
	 *
	 * @Creation date: 25 d�c. 2021 19:38:59
	 * @uml.property name="pere"
	 * @author: fsoudant
	 * @return Returns the String.
	 */
	public String getPere() {
		return pere;
	}

	/**
	 * Insert the method's description here.
	 *
	 * @Creation date: 17 oct. 2024 17:41:17
	 * @uml.property name="x"
	 * @author: francoissoudant
	 * @param <T>
	 * @param participant
	 * @return
	 * @throws ApplicationException
	 * @throws IOException
	 */
	@Override
	public <T extends Participant> double getSimilitude(final T participant) throws ApplicationException, IOException {
		final Cheval cheval = (Cheval) participant;
		double res = 0;
		/**
		 * les codes des deux chevaux doivent être identique
		 */
		if (Tools.equals(this.getCode(), cheval.getCode())) {
			/**
			 * comparaison sur le sexe (Mâle(4) ou Hongre(2) / Femelle(1))
			 */
			// if (getType() != null && cheval.getType() != null)
			// if (getType().getUID() == 4 && cheval.getType().getUID() == 4
			// getType().getUID() < 4 && cheval.getType().getUID() < 4
			// res++;
			// else
			// res = -1;
			/**
			 * comparaison des pères
			 */
			if (res >= 0 && getPere() != null && cheval.getPere() != null)
				if (Tools.equals(Statique.createCode(this.getPere(), Statique.Cheval),
						Statique.createCode(cheval.getPere(), Statique.Cheval)))
					res++;
				else
					res = -1;
			/**
			 * comparaison des mères
			 */
			if (res >= 0 && getMere() != null && cheval.getMere() != null)
				if (Tools.equals(Statique.createCode(this.getMere(), Statique.Cheval),
						Statique.createCode(cheval.getMere(), Statique.Cheval)))
					res++;
				else
					res = -1;
			if (res == 2)
				// pere, mere identiques
				res = 1; // valeur max possible
			else if (res < 0)
				// pere et/ou mere et/ou type différent(s)
				res = 0;
			else {
				// pere et/ou mere inconnu(s)
				// res=0 ou 1
				/**
				 * le père et/ou la mère n'est (ne sont) pas défini(s) dans l'un
				 * et/ou l'autre cheval <br>
				 * <br>
				 * on vérifie donc s'ils ont les mêmes entraineurs et s'ils
				 * pratiquent les mêmes hippodromes
				 */
				int s1 = 0;
				int s2 = 0;
				int t1 = 0;
				int t2 = 0;
				double m1 = 0;
				double m2 = 0;
				CollectionSet<Key> ent1 = this.getEntraineurs();
				CollectionSet<Key> ent2 = cheval.getEntraineurs();
				final boolean web = ent2.size() == 0;
				// on ne récupère pas les entraineurs par le web
				if (!web) {
					for (final Key k1 : ent1) {
						final long uid = k1.get(0) == null ? -1 : ((Long) k1.get(0)).longValue();
						t1 += ((Integer) k1.get(1)).intValue();
						for (final Key k2 : ent2)
							if (k2.get(0) != null && uid == ((Long) k2.get(0)).longValue()) {
								s1 += ((Integer) k1.get(1)).intValue();
								s2 += ((Integer) k2.get(1)).intValue();
							}
					}
					for (final Key k2 : ent2)
						if (k2.get(1) != null)
							t2 += ((Integer) k2.get(1)).intValue();
					m1 = ent1.size() == 0 || ent2.size() == 0 ? 0 : ((double) s1 / t1 + (double) s2 / t2) / 2;
				}
				ent1 = this.getHippodromes();
				ent2 = cheval.getHippodromes();
				s1 = 0;
				s2 = 0;
				t1 = 0;
				t2 = 0;
				for (final Key k1 : ent1) {
					final long uid = k1.get(0) == null ? -1 : ((Long) k1.get(0)).longValue();
					t1 += ((Integer) k1.get(1)).intValue();
					for (final Key k2 : ent2)
						if (k2.get(0) != null && uid == ((Long) k2.get(0)).longValue()) {
							s1 += ((Integer) k1.get(1)).intValue();
							s2 += ((Integer) k2.get(1)).intValue();
						}
				}
				for (final Key k2 : ent2)
					if (k2.get(1) != null)
						t2 += ((Integer) k2.get(1)).intValue();
				m2 = ent1.size() == 0 || ent2.size() == 0 ? 0 : ((double) s1 / t1 + (double) s2 / t2) / 2;
				// ici res a une valeur max=1
				res = (res + res + m1 + m2) / (web ? 3 : 4);
			}
		}
		return res;
	}

	/**
	 * Getter of type.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="type"
	 * @author: fsoudant
	 * @return Returns the TypeCheval.
	 */
	public TypeCheval getType() {
		return type;
	}

	/**
	 * Setter of annee.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="annee"
	 * @author: fsoudant
	 * @param annee The annee to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setAnnee(final Integer annee) throws IOException, ApplicationException {
		if (Tools.notEquals(this.annee, annee)) {
			lock();
			this.annee = annee;
		}
	}

	public void setAnnee(final java.sql.Date au, final Integer age) throws IOException, ApplicationException {
		final Calendar cal = Tools.getCalendar();
		cal.setTime(au);
		this.setAnnee(Integer.valueOf(cal.get(Calendar.YEAR) - age));
	}

	/**
	 * Setter of mere.
	 *
	 * @Creation date: 25 d�c. 2021 19:38:59
	 * @uml.property name="mere"
	 * @author: fsoudant
	 * @param mere The mere to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setMere(String mere) throws IOException, ApplicationException {
		mere = Statique.normaliseNom(mere, this instanceof Cheval ? Statique.Cheval : Statique.JockEntr);
		if (Tools.notEquals(this.mere, mere)) {
			lock();
			this.mere = mere;
		}
	}

	/**
	 * Setter of musique.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="musique"
	 * @author: fsoudant
	 * @param musique The musique to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setMusique(final String musique) throws IOException, ApplicationException {
		if (Tools.notEquals(this.musique, musique)) {
			lock();
			this.musique = musique;
		}
	}

	/**
	 * Setter of pere.
	 *
	 * @Creation date: 25 d�c. 2021 19:38:59
	 * @uml.property name="pere"
	 * @author: fsoudant
	 * @param pere The pere to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setPere(String pere) throws IOException, ApplicationException {
		pere = Statique.normaliseNom(pere, this instanceof Cheval ? Statique.Cheval : Statique.JockEntr);
		if (Tools.notEquals(this.pere, pere)) {
			lock();
			this.pere = pere;
		}
	}

	/**
	 * Setter of type.
	 *
	 * @Creation date: 23 d�c. 2021 19:40:31
	 * @uml.property name="type"
	 * @author: fsoudant
	 * @param type The type to set.
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public void setType(final TypeCheval type) throws IOException, ApplicationException {
		if (Tools.notEquals(this.type, type)) {
			lock();
			this.type = type;
		}
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.fsoudant.turf.Participant#getSeuil()
	 * @uml.property name="x"
	 */
	@Override
	protected double getLimite() {
		return 0.99d;
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.fsoudant.turf.Participant#getSeuil()
	 * @uml.property name="x"
	 */
	@Override
	protected double getSeuil() {
		return 0.35;
	}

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
	@Override
	protected ArrayList<String> prepareQuery() throws ApplicationException, IOException {
		final ArrayList<String> ret = new ArrayList<String>(1);
		ret.add(new StringBuilder("%").append(getCode()).append('%').toString());
		return ret;
	}
}
