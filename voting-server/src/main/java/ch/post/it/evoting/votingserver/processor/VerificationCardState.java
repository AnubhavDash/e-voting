/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

public enum VerificationCardState {
	NOT_SENT,
	SENT,
	CAST,
	BLOCKED,
	WRONG_BALLOT_CASTING_KEY,
	MAX_ALLOWED_LOGIN_ATTEMPTS
}
