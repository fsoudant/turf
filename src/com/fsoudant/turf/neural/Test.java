package com.fsoudant.turf.neural;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;

import javax.mail.internet.MimeUtility;

public class Test {
	public static void main(final String[] args) {
		final String original = "<meta charset=\"UTF-8\"><body><div class=\"h-card\" style=\"font-size:11px;font-family:BookmanOldStyle;color:#075e68\">\n"
				+ " <span class=\"p-mame\" style=\"font-size:12px\">François Soudant</span>\n"
				+ " <div class=\"adr\">\n"
				+ "  <a class=\"p-street-address\" style=\"color:#075e68;text-decoration:none\" href=\"https://www.google.com/maps/dir//50.67390,3.09214\">61, rue Raymond Derain</a><br>\n"
				+ "   <span class=\"p-country-name\">F</span> <span class=\"p-postal-code\">59700</span>\n"
				+ "  <span class=\"p-locality\">Marcq-en-Barœul<br></span>\n" + "  <span class=\"geo\">\n"
				+ "     <abbr class=\"p-latitude\" title=\"50.67390\"></abbr>\n"
				+ "     <abbr class=\"p-longitude\" title=\"3.09214\"></abbr>\n" + "  </span>\n" + " </div>\n"
				+ " <a class=\"p-email\" href=\"mailto:Francois.Soudant@gmail.com\">Francois.Soudant@gmail.com</a>\n"
				+ " <div class=\"p-tel\">+336 70 53 89 54</div>\n" + "</div>\n" + "</body>";
		try {
			final ByteArrayOutputStream baos = new ByteArrayOutputStream();
			final OutputStream encodedOut = MimeUtility.encode(baos, "quoted-printable");
			encodedOut.write(original.getBytes());
			final String encoded = baos.toString();
			System.out.println(encoded);
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}
}
