/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.internal.utils.ByteArrays.cutToBitLength;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.integerToByteArray;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.stringToByteArray;
import static com.google.common.primitives.Bytes.concat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import ch.post.it.evoting.cryptoprimitives.hashing.Argon2;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Factory;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Profile;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.hashing.HashFactory;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.cryptoprimitives.math.Base64;
import ch.post.it.evoting.cryptoprimitives.math.BaseEncodingFactory;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.votingserver.processor.VerificationCardService;

@DisplayName("VerifyAuthenticationChallenge with")
class VerifyAuthenticationChallengeAlgorithmTest {

	private static final int UUID_LENGTH = 32;
	private static final int BASE64_LENGTH = 44;
	private static final List<String> VALID_AUTHENTICATION_STEPS = List.of("authenticateVoter", "sendVote", "confirmVote");
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final Random random = RandomFactory.createRandom();
	;
	private static final Hash hash = HashFactory.createHash();
	private static final Argon2 argon2 = Argon2Factory.createArgon2(Argon2Profile.TEST.getContext());
	private static final Base64 base64 = BaseEncodingFactory.createBase64();

	private static VerificationCardService verificationCardService;
	private static VerifyAuthenticationChallengeAlgorithm algorithm;

	private VerifyAuthenticationChallengeContext context;
	private VerifyAuthenticationChallengeInput input;

	@BeforeAll
	static void setupAll() {
		verificationCardService = mock(VerificationCardService.class);
		algorithm = new VerifyAuthenticationChallengeAlgorithm(verificationCardService, hash, argon2, base64);
	}

	@BeforeEach
	void setup() {
		final String electionEventId = random.genRandomBase16String(UUID_LENGTH);
		final String authenticationStep = VALID_AUTHENTICATION_STEPS.get(SECURE_RANDOM.nextInt(VALID_AUTHENTICATION_STEPS.size()));
		context = new VerifyAuthenticationChallengeContext(electionEventId, authenticationStep);

		final String credentialId = random.genRandomBase16String(UUID_LENGTH);
		final String derivedAuthenticationChallenge = random.genRandomBase64String(BASE64_LENGTH);
		final String baseAuthenticationChallenge = random.genRandomBase64String(BASE64_LENGTH);
		input = new VerifyAuthenticationChallengeInput(credentialId, derivedAuthenticationChallenge, baseAuthenticationChallenge);
	}

	@Test
	@DisplayName("null arguments throws a NullPointerException")
	void verifyAuthenticationChallengeWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> algorithm.verifyAuthenticationChallenge(context, null));
		assertThrows(NullPointerException.class, () -> algorithm.verifyAuthenticationChallenge(null, input));
	}

	@Test
	@DisplayName("with verifiable authentication challenge returns true")
	void verifyAuthenticationChallengeWithCorrectInputReturnsTrue() {
		when(verificationCardService.getAuthenticationAttempts(input.credentialId())).thenReturn(4);
		when(verificationCardService.getLastTimestamp(input.credentialId())).thenReturn(getTimestamp() - 1);
		when(verificationCardService.getLastSuccessfulAuthenticationChallenge(input.credentialId())).thenReturn(
				random.genRandomBase64String(40));
		final VerifyAuthenticationChallengeInput verifyingInput = getAuthenticationChallenge(context.electionEventId(), input.credentialId(),
				context.authenticationStep(), input.baseAuthenticationChallenge());
		final Boolean result = assertDoesNotThrow(() -> algorithm.verifyAuthenticationChallenge(context, verifyingInput));
		assertTrue(result);
	}

	@Test
	@DisplayName("with authentication challenge not verifiable returns false")
	void verifyAuthenticationChallengeWithCorrectInputReturnsFalse() {
		when(verificationCardService.getAuthenticationAttempts(input.credentialId())).thenReturn(4);
		when(verificationCardService.getLastTimestamp(input.credentialId())).thenReturn(getTimestamp() - 1);
		when(verificationCardService.getLastSuccessfulAuthenticationChallenge(input.credentialId())).thenReturn(
				random.genRandomBase64String(40));
		final Boolean result = assertDoesNotThrow(() -> algorithm.verifyAuthenticationChallenge(context, input));
		assertFalse(result);

		verify(verificationCardService, Mockito.times(1)).incrementAuthenticationAttempts(input.credentialId());
	}

	@Test
	@DisplayName("number of attempts equals 5 or greater returns false")
	void verifyAuthenticationChallengeWithNumberOfAttemptsEqualsFiveReturnsFalse() {
		when(verificationCardService.getAuthenticationAttempts(input.credentialId())).thenReturn(5);
		when(verificationCardService.getLastTimestamp(input.credentialId())).thenReturn(getTimestamp() - 1);
		when(verificationCardService.getLastSuccessfulAuthenticationChallenge(input.credentialId())).thenReturn(
				random.genRandomBase64String(40));
		final Boolean result = assertDoesNotThrow(() -> algorithm.verifyAuthenticationChallenge(context, input));
		assertFalse(result);

		verify(verificationCardService, Mockito.times(0)).incrementAuthenticationAttempts(input.credentialId());
	}

	@Test
	@DisplayName("last timestamp greater than current timestamp returns false")
	void verifyAuthenticationChallengeWithLastTimestampGreaterThanCurrentTimestampReturnsFalse() {
		when(verificationCardService.getAuthenticationAttempts(input.credentialId())).thenReturn(4);
		when(verificationCardService.getLastTimestamp(input.credentialId())).thenReturn(getTimestamp() + 1);
		when(verificationCardService.getLastSuccessfulAuthenticationChallenge(input.credentialId())).thenReturn(
				random.genRandomBase64String(40));
		final Boolean result = assertDoesNotThrow(() -> algorithm.verifyAuthenticationChallenge(context, input));
		assertFalse(result);

		verify(verificationCardService, Mockito.times(0)).incrementAuthenticationAttempts(input.credentialId());
	}

	@Test
	@DisplayName("last timestamp greater than current timestamp returns false")
	void verifyAuthenticationChallengeWithLastChallengeEqualsCurrentChallengeReturnsFalse() {
		when(verificationCardService.getAuthenticationAttempts(input.credentialId())).thenReturn(4);
		when(verificationCardService.getLastTimestamp(input.credentialId())).thenReturn(getTimestamp() - 1);
		when(verificationCardService.getLastSuccessfulAuthenticationChallenge(input.credentialId())).thenReturn(
				input.derivedAuthenticationChallenge());
		final Boolean result = assertDoesNotThrow(() -> algorithm.verifyAuthenticationChallenge(context, input));
		assertFalse(result);

		verify(verificationCardService, Mockito.times(0)).incrementAuthenticationAttempts(input.credentialId());
	}

	private long getTimestamp() {
		return Instant.now().getEpochSecond() / 30;
	}

	private VerifyAuthenticationChallengeInput getAuthenticationChallenge(final String electionEventId, final String credentialId,
			final String authenticationStep, final String baseAuthenticationChallenge) {
		final byte[] salt = cutToBitLength(
				hash.recursiveHash(HashableString.from(electionEventId), HashableString.from(credentialId), HashableString.from("derAuth"),
						HashableString.from(authenticationStep)), 128);
		final BigInteger timestamp = BigInteger.valueOf(getTimestamp());
		final byte[] authenticationBytes = argon2.getArgon2id(concat(stringToByteArray(baseAuthenticationChallenge), integerToByteArray(timestamp)),
				salt);
		final String derivedAuthenticationChallenge = base64.base64Encode(authenticationBytes);

		return new VerifyAuthenticationChallengeInput(credentialId, derivedAuthenticationChallenge, baseAuthenticationChallenge);
	}
}
