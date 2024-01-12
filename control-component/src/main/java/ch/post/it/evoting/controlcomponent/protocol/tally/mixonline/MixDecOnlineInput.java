/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.tally.mixonline;

import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateBase64Encoded;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;
import java.util.stream.Stream;

import com.google.common.base.Preconditions;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPrivateKey;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;

/**
 * Regroups the input values needed by the MixDecOnline<sub>j</sub> algorithm.
 *
 * <ul>
 *     <li>c<sub>dec,j-1</sub>, the partially decrypted votes. Not null.</li>
 *     <li>(EL<sub>pk,1</sub>, EL<sub>pk,2</sub>, EL<sub>pk,3</sub>, EL<sub>pk,4</sub>), the CCM election public keys. Not null.</li>
 *     <li>EB<sub>pk</sub>, the electoral board public key. Not null.</li>
 *     <li>EL<sub>sk,j</sub>, the CCM<sub>j</sub> election secret key. Not null.</li>
 *     <li>hvc<sub>j</sub>, the CCM<sub>j</sub> hash of the encrypted, confirmed votes. Not null.</li>
 *     <li>hvc=(hvc<sub>1</sub>,hvc<sub>2</sub>,hvc<sub>3</sub>,hvc<sub>4</sub>), the CCM hashes of the encrypted, confirmed votes. Not null, of size 4 and all entries equal to hvc<sub>j</sub>.</li>
 * </ul>
 */
public class MixDecOnlineInput {

	private final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes;
	private final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys;
	private final ElGamalMultiRecipientPublicKey electoralBoardPublicKey;
	private final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey;
	private final String encryptedConfirmedVotesHash;
	private final List<String> encryptedConfirmedVotesHashes;

	private MixDecOnlineInput(
			final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes,
			final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys,
			final ElGamalMultiRecipientPublicKey electoralBoardPublicKey,
			final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey,
			final String encryptedConfirmedVotesHash,
			final List<String> encryptedConfirmedVotesHashes) {
		this.partiallyDecryptedVotes = partiallyDecryptedVotes;
		this.ccmElectionPublicKeys = ccmElectionPublicKeys;
		this.electoralBoardPublicKey = electoralBoardPublicKey;
		this.ccmjElectionSecretKey = ccmjElectionSecretKey;
		this.encryptedConfirmedVotesHash = encryptedConfirmedVotesHash;
		this.encryptedConfirmedVotesHashes = encryptedConfirmedVotesHashes;
	}

	public GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> getPartiallyDecryptedVotes() {
		return partiallyDecryptedVotes;
	}

	public GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> getCcmElectionPublicKeys() {
		return ccmElectionPublicKeys;
	}

	public ElGamalMultiRecipientPublicKey getElectoralBoardPublicKey() {
		return electoralBoardPublicKey;
	}

	public ElGamalMultiRecipientPrivateKey getCcmjElectionSecretKey() {
		return ccmjElectionSecretKey;
	}

	/**
	 * Builder performing input validations before constructing a {@link MixDecOnlineInput}.
	 */
	public static class Builder {

		private GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes;
		private GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys;
		private ElGamalMultiRecipientPublicKey electoralBoardPublicKey;
		private ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey;
		private String encryptedConfirmedVotesHash;
		private List<String> encryptedConfirmedVotesHashes;

		public Builder setPartiallyDecryptedVotes(final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes) {
			this.partiallyDecryptedVotes = partiallyDecryptedVotes;
			return this;
		}

		public Builder setCcmElectionPublicKeys(
				final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys) {
			this.ccmElectionPublicKeys = ccmElectionPublicKeys;
			return this;
		}

		public Builder setElectoralBoardPublicKey(final ElGamalMultiRecipientPublicKey electoralBoardPublicKey) {
			this.electoralBoardPublicKey = electoralBoardPublicKey;
			return this;
		}

		public Builder setCcmjElectionSecretKey(final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey) {
			this.ccmjElectionSecretKey = ccmjElectionSecretKey;
			return this;
		}

		public Builder setEncryptedConfirmedVotesHash(final String encryptedConfirmedVotesHash) {
			this.encryptedConfirmedVotesHash = encryptedConfirmedVotesHash;
			return this;
		}

		public Builder setEncryptedConfirmedVotesHashes(final List<String> encryptedConfirmedVotesHashes) {
			this.encryptedConfirmedVotesHashes = encryptedConfirmedVotesHashes;
			return this;
		}

		/**
		 * Creates a MixDecryptInput object.
		 *
		 * @throws NullPointerException     if any of the fields are null.
		 * @throws IllegalArgumentException if
		 *                                  <ul>
		 *                                      <li>there are not exactly 4 CCM election public keys</li>
		 *                                      <li>the ciphertexts and the public keys do not have the same group</li>
		 *                                      <li>the secret key does not have the same group order than the public keys</li>
		 *                                      <li>the CCM election public keys do not have the same number of elements as the CCM<sub>j</sub> election secret key</li>
		 *                                      <li>the CCM hashes of the encrypted, confirmed votes are not of size 4.</li>
		 *                                      <li>the CCM hashes of the encrypted, confirmed votes are not all equal to the CCM<sub>j</sub> hash of the encrypted, confirmed votes.</li>
		 *                                  </ul>
		 */
		@SuppressWarnings("java:S117")
		public MixDecOnlineInput build() {
			checkNotNull(partiallyDecryptedVotes);
			checkNotNull(ccmElectionPublicKeys);
			checkNotNull(electoralBoardPublicKey);
			checkNotNull(ccmjElectionSecretKey);
			checkNotNull(encryptedConfirmedVotesHash);
			final List<String> encryptedConfirmedVotesHashesCopy = checkNotNull(encryptedConfirmedVotesHashes).stream()
					.map(Preconditions::checkNotNull)
					.toList();

			// Size checks
			checkArgument(encryptedConfirmedVotesHashesCopy.size() == NODE_IDS.size(), "The must be exactly %s encrypted confirmed votes hashes.",
					NODE_IDS.size());
			checkArgument(ccmElectionPublicKeys.size() == NODE_IDS.size(), "There must be exactly %s CCM election public keys.", NODE_IDS.size());

			// Cross group checks
			checkArgument(ccmElectionPublicKeys.getGroup().hasSameOrderAs(ccmjElectionSecretKey.getGroup()),
					"The CCM election public keys must have the same group order as the CCM_j election secret key.");
			checkArgument(ccmElectionPublicKeys.getGroup().equals(electoralBoardPublicKey.getGroup()),
					"The CCM election public keys must have the same group as the electoral board public key.");
			checkArgument(partiallyDecryptedVotes.getGroup().equals(electoralBoardPublicKey.getGroup()),
					"The partially decrypted votes must have the same group as the public keys.");

			// Cross dimension check
			checkArgument(ccmElectionPublicKeys.getElementSize() == ccmjElectionSecretKey.size(),
					"The CCM election public keys must have the same size as the CCM_j election secret key.");

			// Require
			checkArgument(Stream.concat(Stream.of(encryptedConfirmedVotesHash), encryptedConfirmedVotesHashesCopy.stream())
							.map(hvc -> {
								checkArgument(hvc.length() == BASE64_ENCODED_HASH_OUTPUT_LENGTH,
										"The hash of the encrypted, confirmed votes must be of size %s.", BASE64_ENCODED_HASH_OUTPUT_LENGTH);
								return validateBase64Encoded(hvc);
							})
							.allMatch(hvc_j -> hvc_j.equals(encryptedConfirmedVotesHash)),
					"The view of the initial ciphertexts must be the same for all CCs before mixing begins.");

			return new MixDecOnlineInput(partiallyDecryptedVotes, ccmElectionPublicKeys, electoralBoardPublicKey, ccmjElectionSecretKey,
					encryptedConfirmedVotesHash, encryptedConfirmedVotesHashesCopy);
		}
	}
}
