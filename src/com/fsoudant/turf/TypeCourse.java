/**
 *
 */
package com.fsoudant.turf;

import com.ipl.commun.Item;
import com.ipl.tools.Tools;

/**
 * @author fsoudant Créé le 15 juin 2017
 */
public class TypeCourse extends Item {
	public static TypeCourse getTypeCourse(String libelle) {
		if (libelle != null)
			libelle = libelle.trim();
		return libelle == null || libelle.length() == 0 ? null : //
				(TypeCourse) (Tools.equals("CROSS", libelle) ? Item.getItems(TypeCourse.class)[0] : //
						Tools.equals("HAIES", libelle) ? Item.getItems(TypeCourse.class)[1] : //
								Tools.equals("PLAT", libelle) ? Item.getItems(TypeCourse.class)[2] : //
										Tools.equals("STEEPLE CHASE", libelle) ? Item.getItems(TypeCourse.class)[3] : //
												Tools.equals("TROT ATTELE", libelle)
														? Item.getItems(TypeCourse.class)[4]
														: //
														Tools.equals("TROT MONTE", libelle)
																? Item.getItems(TypeCourse.class)[5]
																: //
																null);
	}

	public TypeCourse() {
		super();
	}

	private TypeCourse(final byte unUID, final String unLibelle) {
		super(unUID, unLibelle);
	}

	@Override
	public Item[] getLocalItem() {
		return new TypeCourse[] { //
				new TypeCourse((byte) 0, "Cross"), //
				new TypeCourse((byte) 1, "Haies"), //
				new TypeCourse((byte) 2, "Plat"), //
				new TypeCourse((byte) 3, "Steeple Chase"), //
				new TypeCourse((byte) 4, "Trot Attelé"), //
				new TypeCourse((byte) 5, "Trot Monté") };
	}
}
