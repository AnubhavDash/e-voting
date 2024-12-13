/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.domain;

import java.util.Objects;

public class LongVoteCastReturnCodesShareEntityKey {
	private String verificationCardId;
	private int confirmationAttempts = 1;

	public LongVoteCastReturnCodesShareEntityKey() {
	}

	public LongVoteCastReturnCodesShareEntityKey(final String verificationCardId, final int confirmationAttempts) {
		this.verificationCardId = verificationCardId;
		this.confirmationAttempts = confirmationAttempts;
	}

	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final LongVoteCastReturnCodesShareEntityKey that = (LongVoteCastReturnCodesShareEntityKey) o;
		return confirmationAttempts == that.confirmationAttempts && Objects.equals(verificationCardId, that.verificationCardId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(verificationCardId, confirmationAttempts);
	}
}
