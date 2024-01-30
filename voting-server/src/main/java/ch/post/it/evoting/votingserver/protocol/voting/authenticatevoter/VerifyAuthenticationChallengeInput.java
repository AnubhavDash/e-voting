/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.protocol.voting.authenticatevoter;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateBase64Encoded;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static ch.post.it.evoting.votingserver.process.Constants.TWO_POW_256;
import static com.google.common.base.Preconditions.checkArgument;

import java.math.BigInteger;

/**
 * Regroups the input values needed by the VerifyAuthenticationChallenge algorithm.
 */
public record VerifyAuthenticationChallengeInput(String credentialId, String derivedAuthenticationChallenge, String baseAuthenticationChallenge,
												 BigInteger authenticationNonce) {

	public VerifyAuthenticationChallengeInput {
		validateUUID(credentialId);
		validateBase64Encoded(derivedAuthenticationChallenge);
		validateBase64Encoded(baseAuthenticationChallenge);
		checkArgument(authenticationNonce.compareTo(BigInteger.ZERO) >= 0);
		checkArgument(authenticationNonce.compareTo(TWO_POW_256) < 0);
	}
}
