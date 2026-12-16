/**
 *
 */
package com.fsoudant.turf;

import com.ipl.commun.Item;

/**
 * @author fsoudant Créé le 15 juin 2017
 */
public class TypeFer extends Item {
	public static final byte A = 0;
	public static final byte AP = 2;
	public static final byte P = 1;

	public static TypeFer getTypeFer(final String libelle) {
		if (libelle != null)
			libelle.trim();
		return libelle == null || libelle.length() == 0 ? null : //
				libelle.contains("df1") ? Item.getItem(TypeFer.class, 0) : //
						libelle.contains("df2") ? Item.getItem(TypeFer.class, 1) : //
								libelle.contains("df3") ? Item.getItem(TypeFer.class, 2) : null;
	}

	public TypeFer() {
		super();
	}

	private TypeFer(final byte unUID, final String unLibelle) {
		super(unUID, unLibelle);
	}

	@Override
	public Item[] getLocalItem() {
		return new TypeFer[] { new TypeFer(A, "Antérieurs"), new TypeFer(P, "Postérieurs"),
				new TypeFer((byte) 2, "Déféré") };
	}
}
