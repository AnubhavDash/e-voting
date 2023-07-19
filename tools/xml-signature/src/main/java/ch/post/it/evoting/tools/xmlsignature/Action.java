/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.tools.xmlsignature;

import java.nio.file.Path;
import java.security.SignatureException;

import ch.post.it.evoting.evotinglibraries.xml.XmlSigner;

public enum Action {

	SIGN() {
		@Override
		public boolean apply(final XmlSigner<?> xmlSigner, final Path filePath) {
			try {
				xmlSigner.sign(filePath);
				return true;
			} catch (final SignatureException e) {
				throw new IllegalStateException(String.format("An error occurred signing the file. [filePath: %s]", filePath), e);
			}
		}
	},
	VERIFY() {
		@Override
		public boolean apply(final XmlSigner<?> xmlSigner, final Path filePath) {
			try {
				return xmlSigner.verify(filePath);
			} catch (final Exception e) {
				throw new IllegalStateException(String.format("An error occurred verifying the signature of the file. [filePath: %s]", filePath), e);
			}
		}
	};

	public abstract boolean apply(final XmlSigner<?> xmlSigner, final Path filePath);
}
