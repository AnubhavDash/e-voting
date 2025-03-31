/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.tally.disputeresolver;

import static ch.post.it.evoting.cryptoprimitives.math.GroupVector.toGroupVector;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base64Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.test.tools.TestGroupSetup;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ExponentiationProof;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

class ExtractedVerificationCardTest extends TestGroupSetup {

	private static final int NUM_ELEMENTS = 10;

	private final Random random = RandomFactory.createRandom();
	private final Alphabet base64Alphabet = Base64Alphabet.getInstance();

	private GroupVector<GroupVector<GqElement, GqGroup>, GqGroup> exponentiatedGammas;
	private GroupVector<GroupVector<ExponentiationProof, ZqGroup>, ZqGroup> exponentiationProofs;
	private ElGamalMultiRecipientCiphertext encryptedVote;
	private ElGamalMultiRecipientCiphertext exponentiatedEncryptedVote;
	private ElGamalMultiRecipientCiphertext encryptedPartialChoiceReturnCode;
	private ImmutableList<String> hashedLongVoteCastReturnCodeShares;

	@BeforeEach
	void setUp() {
		exponentiatedGammas = ControlComponentNode.ids().stream()
				.map(i -> gqGroupGenerator.genRandomGqElementVector(NUM_ELEMENTS))
				.collect(toGroupVector());
		exponentiationProofs = ControlComponentNode.ids().stream()
				.map(i -> genRandomExponentiationProofVector())
				.collect(toGroupVector());
		encryptedVote = elGamalGenerator.genRandomCiphertext(1);
		exponentiatedEncryptedVote = elGamalGenerator.genRandomCiphertext(1);
		encryptedPartialChoiceReturnCode = elGamalGenerator.genRandomCiphertext(NUM_ELEMENTS);
		hashedLongVoteCastReturnCodeShares = ControlComponentNode.ids().stream()
				.map(j -> random.genRandomString(BASE64_ENCODED_HASH_OUTPUT_LENGTH, base64Alphabet))
				.collect(ImmutableList.toImmutableList());
	}

	@Test
	@DisplayName("invalid verification card id throws FailedValidationException")
	void invalidVerificationCardId() {
		assertThrows(FailedValidationException.class,
				() -> new ExtractedVerificationCard("invalidId", exponentiatedGammas, exponentiationProofs, encryptedVote, exponentiatedEncryptedVote,
						encryptedPartialChoiceReturnCode, hashedLongVoteCastReturnCodeShares));
	}

	private GroupVector<ExponentiationProof, ZqGroup> genRandomExponentiationProofVector() {
		return IntStream.range(0, NUM_ELEMENTS)
				.mapToObj(i ->
						new ExponentiationProof(zqGroupGenerator.genRandomZqElementMember(), zqGroupGenerator.genRandomZqElementMember()))
				.collect(toGroupVector());
	}

}
