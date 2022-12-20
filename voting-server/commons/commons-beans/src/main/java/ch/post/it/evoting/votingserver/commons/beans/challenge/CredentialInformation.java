/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.commons.beans.challenge;

import ch.post.it.evoting.domain.election.errors.SyntaxErrorGroup;

import jakarta.validation.constraints.NotNull;

/**
 * Class representing the credential information.
 */
public class CredentialInformation {

	@NotNull(groups = SyntaxErrorGroup.class)
	private String credentialId;

	/**
	 * Returns the current value of the field credentialId.
	 *
	 * @return Returns the credentialId.
	 */
	public String getCredentialId() {
		return credentialId;
	}

	/**
	 * Sets the value of the field credentialId.
	 *
	 * @param credentialId The credentialId to set.
	 */
	public void setCredentialId(final String credentialId) {
		this.credentialId = credentialId;
	}

}
