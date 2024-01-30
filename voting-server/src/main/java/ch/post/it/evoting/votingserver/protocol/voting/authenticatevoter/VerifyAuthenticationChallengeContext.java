/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.protocol.voting.authenticatevoter;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.votingserver.process.voting.AuthenticationStep;

/**
 * Regroups the context values needed by the VerifyAuthenticationChallenge algorithm.
 */
public record VerifyAuthenticationChallengeContext(String electionEventId, AuthenticationStep authenticationStep) {

	public VerifyAuthenticationChallengeContext {
		validateUUID(electionEventId);
		checkNotNull(authenticationStep);
	}

}
