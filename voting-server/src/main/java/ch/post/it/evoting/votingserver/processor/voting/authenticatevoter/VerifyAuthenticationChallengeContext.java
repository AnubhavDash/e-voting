/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;
import java.util.List;

/**
 * Regroups the context values needed by the VerifyAuthenticationChallenge algorithm.
 */
public record VerifyAuthenticationChallengeContext(String electionEventId, String authenticationStep) {

	public VerifyAuthenticationChallengeContext {
		validateUUID(electionEventId);
		checkNotNull(authenticationStep);
		final List<String> authenticationSteps = Arrays.stream(AuthenticationSteps.values()).map(AuthenticationSteps::name).toList();
		checkArgument(authenticationSteps.contains(authenticationStep), "The authentication step must be one of %s",
				authenticationSteps);
	}
}
