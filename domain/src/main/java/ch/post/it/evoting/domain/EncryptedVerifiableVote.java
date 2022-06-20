/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ExponentiationProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.PlaintextEqualityProof;

public record EncryptedVerifiableVote(ContextIds contextIds,
									  ElGamalMultiRecipientCiphertext encryptedVote,
									  ElGamalMultiRecipientCiphertext exponentiatedEncryptedVote,
									  ElGamalMultiRecipientCiphertext encryptedPartialChoiceReturnCodes,
									  ExponentiationProof exponentiationProof,
									  PlaintextEqualityProof plaintextEqualityProof) implements HashableList {

	public EncryptedVerifiableVote {
		checkNotNull(contextIds);
		checkNotNull(encryptedVote);
		checkNotNull(exponentiatedEncryptedVote);
		checkNotNull(encryptedPartialChoiceReturnCodes);
		checkNotNull(exponentiationProof);
		checkNotNull(plaintextEqualityProof);
	}

	@Override
	public List<Hashable> toHashableForm() {

		return List.of(contextIds,
				encryptedVote,
				exponentiatedEncryptedVote,
				encryptedPartialChoiceReturnCodes,
				exponentiationProof,
				plaintextEqualityProof);

	}
}
