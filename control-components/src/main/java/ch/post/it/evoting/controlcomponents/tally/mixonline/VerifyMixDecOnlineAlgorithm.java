/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents.tally.mixonline;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.integerToString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.google.common.collect.Streams;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamal;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.mixnet.Mixnet;
import ch.post.it.evoting.cryptoprimitives.mixnet.ShuffleArgument;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.VerifiableDecryptions;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProof;
import ch.post.it.evoting.domain.tally.VerifyMixDecInput;

/**
 * Implements the VerifyMixDecOnline_j algorithm.
 */
@Service
public class VerifyMixDecOnlineAlgorithm {

	private static final String MIX_DEC_ONLINE = "MixDecOnline";

	private final Mixnet mixnet;
	private final ElGamal elGamal;
	private final ZeroKnowledgeProof zeroKnowledgeProof;

	public VerifyMixDecOnlineAlgorithm(
			final Mixnet mixnet,
			final ElGamal elGamal,
			final ZeroKnowledgeProof zeroKnowledgeProof) {
		this.mixnet = mixnet;
		this.elGamal = elGamal;
		this.zeroKnowledgeProof = zeroKnowledgeProof;
	}

	/**
	 * Verifies the preceding control components' mixing and decryption proofs. This is not done by the very first control component.
	 *
	 * @param context the {@link VerifyMixDecOnlineContext} containing the needed ids.
	 * @param input   the {@link VerifyMixDecInput} containing the needed inputs.
	 * @return {@code true} all preceding shuffle and decryption proofs are verified, {@code false} otherwise.
	 * @throws NullPointerException     if any parameter is null.
	 * @throws IllegalArgumentException if
	 *                                  <ul>
	 *                                      <li>There are less than two votes.</li>
	 *                                      <li>The ciphertexts element size does not match the number of allowed write-ins + 1.</li>
	 *                                      <li>The ciphertexts element size is not smaller or equal to the election public key size.</li>
	 *                                      <li>There is not the expected number of verifiable shuffles.</li>
	 *                                      <li>There is not the expected number of verifiable decryptions.</li>
	 *                                  </ul>
	 */
	@SuppressWarnings("java:S117")
	public boolean verifyMixDecOnline(final VerifyMixDecOnlineContext context, final VerifyMixDecInput input) {
		checkNotNull(context);
		checkNotNull(input);

		// Cross-group check
		checkArgument(context.encryptionGroup.equals(input.electionPublicKey().getGroup()),
				"The context and the input must have the same group. [context group: %s, input group: %s]", context.encryptionGroup,
				input.electionPublicKey().getGroup());

		// Requires.
		final int N_c_hat = input.initialCiphertexts().size();
		checkArgument(N_c_hat >= 2, "There must be at least two votes.");

		final int l = input.initialCiphertexts().getElementSize();
		final int delta_hat = context.numberOfAllowedWriteInsPlusOne();
		checkArgument(l == delta_hat, "The ciphertexts size must be the number of allowed write-ins + 1. [l: %s, delta_hat: %s]", l, delta_hat);

		final int delta = input.electionPublicKey().size();
		// Ciphertext size positivity ensured by ElGamalCiphertext.
		// Public keys consistency ensured by VerifyMixDecInput.

		// Size checks.
		final int j = context.nodeId();
		final int verifiableShufflesSize = input.precedingVerifiableShuffledVotes().size();
		checkArgument(verifiableShufflesSize == j - 1, "Wrong number of verifiable shuffles. [expected: %s, actual: %s]", j - 1,
				verifiableShufflesSize);
		final int verifiableDecryptionsSize = input.precedingVerifiableDecryptedVotes().size();
		checkArgument(verifiableDecryptionsSize == j - 1, "Wrong number of verifiable decryptions. [expected: %s, actual: %s]",
				j - 1, verifiableDecryptionsSize);

		// Context
		final String ee = context.electionEventId();
		final String bb = context.ballotBoxId();

		// Variables.
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> c_init_j = input.initialCiphertexts();
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> c_mix_1 = input.precedingVerifiableShuffledVotes().get(0)
				.shuffledCiphertexts();
		final ShuffleArgument pi_mix_1 = input.precedingVerifiableShuffledVotes().get(0).shuffleArgument();
		final VerifiableDecryptions c_dec_1_pi_dec_1 = input.precedingVerifiableDecryptedVotes().get(0);
		final ElGamalMultiRecipientPublicKey EL_pk = input.electionPublicKey();
		final List<ElGamalMultiRecipientPublicKey> EL_pk_1to4 = input.ccmElectionPublicKeys();
		final ElGamalMultiRecipientPublicKey EB_pk = input.electoralBoardPublicKey();

		final ElGamalMultiRecipientPublicKey EL_pk_1 = EL_pk_1to4.get(0);

		// Operation.
		final List<ElGamalMultiRecipientPublicKey> EL_pk_prime = EL_pk_1to4.stream()
				.map(EL_pk_k -> GroupVector.from(EL_pk_k.getKeyElements().subList(0, delta)))
				.map(ElGamalMultiRecipientPublicKey::new)
				.toList();

		final boolean shuffleVerif_1 = mixnet.verifyShuffle(c_init_j, c_mix_1, pi_mix_1, EL_pk).isVerified();

		final List<String> i_aux_1 = Arrays.asList(ee, bb, MIX_DEC_ONLINE, integerToString(1));
		final boolean decryptVerif_1 = zeroKnowledgeProof.verifyDecryptions(c_mix_1, EL_pk_1, c_dec_1_pi_dec_1, i_aux_1).isVerified();

		record Verifs(boolean shuffleVerif_k, boolean decryptVerif_k) {
		}

		// Due to 0-indexing in java, indexes [2, j), become indexes [1, j - 1)
		final List<Verifs> verifs = IntStream.range(1, j - 1).parallel()
				.mapToObj(k -> {
					final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> publicKeys = Streams.concat(
									EL_pk_prime.subList(k, EL_pk_prime.size()).stream(),
									Stream.of(EB_pk))
							.collect(GroupVector.toGroupVector());
					final ElGamalMultiRecipientPublicKey EL_pk_bar = elGamal.combinePublicKeys(publicKeys);

					final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> c_dec_k_minus_one = input.precedingVerifiableDecryptedVotes()
							.get(k - 1).getCiphertexts();
					final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> c_mix_k = input.precedingVerifiableShuffledVotes().get(k)
							.shuffledCiphertexts();
					final ShuffleArgument pi_mix_k = input.precedingVerifiableShuffledVotes().get(k).shuffleArgument();
					final boolean shuffleVerif_k = mixnet.verifyShuffle(c_dec_k_minus_one, c_mix_k, pi_mix_k, EL_pk_bar).isVerified();

					final List<String> i_aux_k = Arrays.asList(ee, bb, MIX_DEC_ONLINE, integerToString(k + 1));
					final ElGamalMultiRecipientPublicKey EL_pk_k = EL_pk_1to4.get(k);
					final VerifiableDecryptions c_dec_k_pi_dec_k = input.precedingVerifiableDecryptedVotes().get(k);
					final boolean decryptVerif_k = zeroKnowledgeProof.verifyDecryptions(c_mix_k, EL_pk_k, c_dec_k_pi_dec_k, i_aux_k).isVerified();

					return new Verifs(shuffleVerif_k, decryptVerif_k);
				})
				.toList();

		return Streams.concat(Stream.of(decryptVerif_1 && shuffleVerif_1),
						verifs.stream().map(verifs_k -> verifs_k.decryptVerif_k && verifs_k.shuffleVerif_k)) // k in [2, j)
				.reduce(Boolean.TRUE, Boolean::logicalAnd);
	}

	/**
	 * Regroups the context information needed by the VerifyMixDecOnline_j algorithm.
	 */
	public record VerifyMixDecOnlineContext(GqGroup encryptionGroup, int nodeId, String electionEventId, String ballotBoxId,
											int numberOfAllowedWriteInsPlusOne) {

		/**
		 * Construct the context.
		 *
		 * @throws FailedValidationException if the ids are invalid.
		 * @throws NullPointerException      if the ids are null.
		 */
		public VerifyMixDecOnlineContext {
			checkNotNull(encryptionGroup);
			validateUUID(electionEventId);
			validateUUID(ballotBoxId);
		}

	}

}
