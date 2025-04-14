/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.tally.disputeresolver;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base64Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.domain.generators.ControlComponentExtractedConfirmedVerificationCardsPayloadGenerator;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

@DisplayName("An ExtractedConfirmedVerificationCard constructed with")
class ExtractedConfirmedVerificationCardTest {

	private String verificationCardId;
	private ExtractedPartiallyDecryptedPCC partiallyDecryptedPCC;
	private ExtractedEncryptedVote encryptedVote;
	private ImmutableList<String> hashedLongVoteCastReturnCodeShares;

	@BeforeEach
	void setup() {
		final ControlComponentExtractedConfirmedVerificationCardsPayloadGenerator generator = new ControlComponentExtractedConfirmedVerificationCardsPayloadGenerator();
		final ExtractedConfirmedVerificationCard extractedConfirmedVerificationCard = generator.generateExtractedConfirmedVerificationCard();

		verificationCardId = extractedConfirmedVerificationCard.verificationCardId();
		partiallyDecryptedPCC = extractedConfirmedVerificationCard.partiallyDecryptedPCC();
		encryptedVote = extractedConfirmedVerificationCard.encryptedVote();
		hashedLongVoteCastReturnCodeShares = extractedConfirmedVerificationCard.hashedLongVoteCastReturnCodeShares();
	}

	@Test
	@DisplayName("null arguments throws NullPointerException")
	void constructWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class,
				() -> new ExtractedConfirmedVerificationCard(null, partiallyDecryptedPCC, encryptedVote, hashedLongVoteCastReturnCodeShares));
		assertThrows(NullPointerException.class,
				() -> new ExtractedConfirmedVerificationCard(verificationCardId, null, encryptedVote, hashedLongVoteCastReturnCodeShares));
		assertThrows(NullPointerException.class,
				() -> new ExtractedConfirmedVerificationCard(verificationCardId, partiallyDecryptedPCC, null, hashedLongVoteCastReturnCodeShares));
		assertThrows(NullPointerException.class,
				() -> new ExtractedConfirmedVerificationCard(verificationCardId, partiallyDecryptedPCC, encryptedVote, null));
	}

	@Test
	@DisplayName("an invalid verification card id throws IllegalArgumentException")
	void constructWithInvalidVerificationCardIdThrows() {
		assertThrows(FailedValidationException.class,
				() -> new ExtractedConfirmedVerificationCard("invalid verification card id", partiallyDecryptedPCC, encryptedVote,
						hashedLongVoteCastReturnCodeShares));
	}

	@Test
	@DisplayName("an invalid number of hashedLongVoteCastReturnCodeShares throws IllegalArgumentException")
	void constructWithInvalidNumberOfHashedLVCCSharesThrows() {
		final Random random = RandomFactory.createRandom();
		final Alphabet base64Alphabet = Base64Alphabet.getInstance();
		final ImmutableList<String> invalidHashedLongVoteCastReturnCodeShares = Stream.generate(
						() -> random.genRandomString(BASE64_ENCODED_HASH_OUTPUT_LENGTH, base64Alphabet))
				.limit(ControlComponentNode.ids().size() + 1)
				.collect(ImmutableList.toImmutableList());

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new ExtractedConfirmedVerificationCard(verificationCardId, partiallyDecryptedPCC, encryptedVote,
						invalidHashedLongVoteCastReturnCodeShares));

		final String expected = String.format("There must be exactly %s hashed Long Vote Cast Return Code shares.",
				ControlComponentNode.ids().size());
		assertEquals(expected, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("different groups throws IllegalArgumentException")
	void constructWithDifferentGroupsThrows() {
		final ControlComponentExtractedConfirmedVerificationCardsPayloadGenerator otherGroupGenerator = new ControlComponentExtractedConfirmedVerificationCardsPayloadGenerator(
				GroupTestData.getGroupP59());
		final ExtractedPartiallyDecryptedPCC otherGroupPartiallyDecryptedPCC = otherGroupGenerator.generateExtractedConfirmedVerificationCard()
				.partiallyDecryptedPCC();

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new ExtractedConfirmedVerificationCard(verificationCardId, otherGroupPartiallyDecryptedPCC, encryptedVote,
						hashedLongVoteCastReturnCodeShares));

		final String expected = "The encryption groups of the partially decrypted PCC and encrypted vote must be the same.";
		assertEquals(expected, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("valid arguments does not throw")
	void constructWithValidArgumentsCreatesInstance() {
		assertDoesNotThrow(() -> new ExtractedConfirmedVerificationCard(verificationCardId, partiallyDecryptedPCC, encryptedVote,
				hashedLongVoteCastReturnCodeShares));
	}
}
