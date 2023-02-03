/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.xml;

import static com.google.common.base.Preconditions.checkNotNull;

public class XmlUtils {

	private static final String REPLACE_CHARACTERS = "[\r\n\t]";
	private static final String LEADING_SPACE = "^ *";
	private static final String TRAILING_SPACE = " *$";
	private static final String REPEATED_SPACE = " +";

	/**
	 * Normalize a string according to the xs:token specification https://www.w3.org/TR/xmlschema-2/#token
	 * @param toNormalize the string to normalize
	 * @return the normalized String
	 */
	public static String xsTokenNormalize(final String toNormalize) {
		checkNotNull(toNormalize);
		return toNormalize.replaceAll(REPLACE_CHARACTERS, " ")
				.replaceFirst(LEADING_SPACE, "")
				.replaceFirst(TRAILING_SPACE, "")
				.replaceAll(REPEATED_SPACE, " ");
	}
}
