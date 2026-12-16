/**
 *
 */
package com.fsoudant.turf;

import java.io.IOException;

import com.ipl.tools.ApplicationException;
import com.ipl.tools.CollectionSet;
import com.ipl.tools.Key;

/**
 * @author fsoudant Créé le 23 déc. 2021
 */
public class Entraineur extends Participant {
	/**
	 *
	 */
	public Entraineur() {
		super();
	}

	public Entraineur(final String nom) throws IOException, ApplicationException {
		super(nom);
	}

	/**
	 * @param nom
	 * @param id
	 * @throws ApplicationException
	 * @throws IOException
	 */
	public Entraineur(final String nom, final String id) throws IOException, ApplicationException {
		super(nom, id);
	}

	/**
	 * (non-Javadoc)
	 *
	 * @see com.fsoudant.turf.Participant#getSimilitude(com.fsoudant.turf.Participant)
	 * @uml.property name="x"
	 */
	@Override
	public <T extends Participant> double getSimilitude(final T entraineur) throws ApplicationException, IOException {
		double res = 0;
		boolean r = false;
		if (entraineur != null) {
			double v = 0;
			double m1 = 0;
			double m2 = 0;
			r = this.getNom() != null && this.getNom().length() > 0 && entraineur.getNom() != null
					&& entraineur.getNom().length() > 0;
			if (r) {
				v = new Similitude(this.getCode(), entraineur.getCode()).getSimilitude();
				r = v > getLimite();
				if (r) {
					CollectionSet<Key> ent1 = this.getChevaux();
					CollectionSet<Key> ent2 = entraineur.getChevaux();
					int s1 = 0;
					int s2 = 0;
					int t1 = 0;
					int t2 = 0;
					for (final Key k1 : ent1) {
						if (k1.get(1) == null)
							continue;
						final long uid = ((Long) k1.get(0)).longValue();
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
					ent1 = this.getHippodromes();
					ent2 = entraineur.getHippodromes();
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
					res = (v + v + v + m1 + m2) / 5;
				}
			}
		}
		return r ? res : 0;
	}

	@Override
	protected double getLimite() {
		return 0.5;
	}

	@Override
	protected double getSeuil() {
		return 0.37;
	}
}
