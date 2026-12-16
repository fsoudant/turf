/**
 *
 */
package com.fsoudant.turf;

import com.ipl.commun.Item;

/**
 * @author fsoudant Créé le 15 juin 2017
 */
public class TypeCheval extends Item {
	public static final byte F = 4;
	public static final byte H = 2;
	public static final byte M = 1;

	public static TypeCheval getTypeCheval(final char sexe) {
		return sexe == 'M' ? Item.getItems(TypeCheval.class)[0]//
				: sexe == 'H' ? Item.getItems(TypeCheval.class)[1] : //
						sexe == 'F' ? Item.getItems(TypeCheval.class)[2] : null;
	}

	public TypeCheval() {
		super();
	}

	private TypeCheval(final byte unUID, final String unLibelle) {
		super(unUID, unLibelle);
	}

	@Override
	public Item[] getLocalItem() {
		return new TypeCheval[] { new TypeCheval(M, "Mâle"), new TypeCheval(H, "Hongre"),
				new TypeCheval(F, "Femelle"), };
	}
}
