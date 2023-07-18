/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.tools.xmlsignature;

import ch.post.it.evoting.domain.signers.CantonConfigSigner;
import ch.post.it.evoting.domain.signers.SetupComponentEvotingPrintSigner;
import ch.post.it.evoting.domain.signers.XmlSigner;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

public enum Signer {

	CONFIG(CantonConfigSigner.class, Alias.CANTON),
	PRINT(SetupComponentEvotingPrintSigner.class, Alias.SDM_CONFIG);

	private final Class<? extends XmlSigner<?>> signerClass;
	private final Alias signingAlias;

	Signer(final Class<? extends XmlSigner<?>> signerClass, final Alias signingAlias) {
		this.signerClass = signerClass;
		this.signingAlias = signingAlias;
	}

	public Class<? extends XmlSigner<?>> getSignerClass() {
		return signerClass;
	}

	public Alias getSigningAlias() {
		return signingAlias;
	}
}
