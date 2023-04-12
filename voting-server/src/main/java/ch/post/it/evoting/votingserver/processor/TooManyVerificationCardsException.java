/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

public class TooManyVerificationCardsException extends Exception {

	private static final long serialVersionUID = 1;

	public TooManyVerificationCardsException(final Throwable cause) {
		super(cause);
	}

	public TooManyVerificationCardsException(final String message) {
		super(message);
	}

	public TooManyVerificationCardsException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
