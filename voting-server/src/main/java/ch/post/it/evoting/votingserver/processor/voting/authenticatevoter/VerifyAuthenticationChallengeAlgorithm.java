/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.internal.utils.ByteArrays.cutToBitLength;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.integerToByteArray;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.stringToByteArray;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.primitives.Bytes.concat;

import java.math.BigInteger;
import java.time.Instant;

import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.hashing.Argon2;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.cryptoprimitives.math.Base64;
import ch.post.it.evoting.votingserver.processor.VerificationCardService;

@Service
public class VerifyAuthenticationChallengeAlgorithm {

	private final VerificationCardService verificationCardService;
	private final Hash hash;
	private final Argon2 argon2;
	private final Base64 base64;

	public VerifyAuthenticationChallengeAlgorithm(
			final VerificationCardService verificationCardService,
			final Hash hash,
			final Argon2 argon2,
			final Base64 base64) {
		this.verificationCardService = verificationCardService;
		this.hash = hash;
		this.argon2 = argon2;
		this.base64 = base64;
	}

	/**
	 * Verifies the authentication challenge of a given verification card.
	 * <p>
	 *     The verification is successful if all of the following are all fulfilled:
	 *     <ul>
	 *         <li>The number of failed authentication attempts for the given verification card must be strictly smaller than 5.</li>
	 *         <li>The time stamp of the last successful authentication attempt must be strictly smaller than the current timestamp.</li>
	 *         <li>The authentication challenge of the last successful authentication must be different from the current challenge.</li>
	 *         <li>The current authentication challenge must correspond to the expected challenge for the current timestamp.</li>
	 *     </ul>
	 * </p>
	 *
	 * @param context the {@link VerifyAuthenticationChallengeContext} containing the election event id and the authentication step. Must be non-null.
	 * @param input the {@link VerifyAuthenticationChallengeInput} containing the credential id and the challenges to be verified. Must be non-null.
	 * @return {@code true} if the verification was successful, {@code false} if not.
	 * @throws NullPointerException if the context or the input is null.
	 */
	@SuppressWarnings("java:S117")
	public boolean verifyAuthenticationChallenge(final VerifyAuthenticationChallengeContext context, final VerifyAuthenticationChallengeInput input) {
		checkNotNull(context);
		checkNotNull(input);

		final String ee = context.electionEventId();
		final String authStep = context.authenticationStep();

		final String credentialID_id = input.credentialId();
		final String hhAuth_id = input.derivedAuthenticationChallenge();
		final String hAuth_id = input.baseAuthenticationChallenge();

		final long TS = getTimeStamp();
		final long T_1 = TS / 30;
		final long T_0 = T_1 - 1;
		final int attempts_id = verificationCardService.getAuthenticationAttempts(credentialID_id);
		final long T_last = verificationCardService.getLastTimestamp(credentialID_id);
		final String hhAuth_id_last = verificationCardService.getLastSuccessfulAuthenticationChallenge(credentialID_id);

		if ((attempts_id >= 5) || (T_last >= T_1) || (hhAuth_id_last.equals(hhAuth_id))) {
			return false;
		}
		final byte[] salt_id = cutToBitLength(hash.recursiveHash(HashableString.from(ee),
						HashableString.from(credentialID_id),
						HashableString.from("derAuth"),
						HashableString.from(authStep)),
				128);
		final byte[] bhhAuth_id_1_prime = argon2.getArgon2id(concat(stringToByteArray(hAuth_id), integerToByteArray(BigInteger.valueOf(T_1))), salt_id);
		final String hhAuth_id_1_prime = base64.base64Encode(bhhAuth_id_1_prime);
		final byte[] bhhAuth_id_0_prime = argon2.getArgon2id(concat(stringToByteArray(hAuth_id), integerToByteArray(BigInteger.valueOf(T_0))), salt_id);
		final String hhAuth_id_0_prime = base64.base64Encode(bhhAuth_id_0_prime);

		if (hhAuth_id_1_prime.equals(hhAuth_id) || hhAuth_id_0_prime.equals(hhAuth_id)) {
			verificationCardService.setLastTimestampAndSuccessfulAuthenticationChallenge(credentialID_id, T_1, hhAuth_id);
			return true;
		} else {
			verificationCardService.incrementAuthenticationAttempts(credentialID_id);
			return false;
		}
	}

	private long getTimeStamp() {
		return Instant.now().getEpochSecond();
	}
}
