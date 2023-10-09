/*
 * (c) Copyright 2023 Swiss Post Ltd
 */
package ch.post.it.evoting.domain.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BCK_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.SVK_LENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;

class VoterInitialCodesPayloadTest {

	private static final Random RANDOM = RandomFactory.createRandom();

	private String electionEventId;
	private String verificationCardSetId;
	private List<VoterInitialCodes> voterInitialCodesList;

	@BeforeEach
	void setup() {
		electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		voterInitialCodesList = Stream.generate(this::generateVoterInitialCodes).limit(5).toList();
	}

	@Test
	void constructWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> new VoterInitialCodesPayload(null, verificationCardSetId, voterInitialCodesList));
		assertThrows(NullPointerException.class, () -> new VoterInitialCodesPayload(electionEventId, null, voterInitialCodesList));
		assertThrows(NullPointerException.class, () -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, null));
	}

	@Test
	void constructWithEmptyVoterInitialCodesListThrows() {
		final List<VoterInitialCodes> emptyList = List.of();
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, emptyList));
		assertEquals("The voter initial codes list must not be empty.", Throwables.getRootCause(exception).getMessage());
	}

	@Test
	void constructWithVoterInitialCodesListContainingNullThrows() {
		final List<VoterInitialCodes> voterInitialCodesWithNull = new ArrayList<>(voterInitialCodesList);
		voterInitialCodesWithNull.add(null);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, voterInitialCodesWithNull));
		assertEquals("The voter initial codes list must not contain null elements.", Throwables.getRootCause(exception).getMessage());
	}

	@Test
	void constructWithDuplicateVoterIdentificationThrows() {
		final List<VoterInitialCodes> voterInitialCodesWithDuplicateVoterIdentification = new ArrayList<>(voterInitialCodesList);
		final VoterInitialCodes newVoterInitialCodes = generateVoterInitialCodes();
		final VoterInitialCodes voterInitialCodesDuplicateVoterIdentification = new VoterInitialCodes(voterInitialCodesList.get(0).voterIdentification(),
				newVoterInitialCodes.votingCardId(), newVoterInitialCodes.verificationCardId(), newVoterInitialCodes.startVotingKey(),
				newVoterInitialCodes.extendedAuthenticationFactor(), newVoterInitialCodes.ballotCastingKey());
		voterInitialCodesWithDuplicateVoterIdentification.add(voterInitialCodesDuplicateVoterIdentification);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, voterInitialCodesWithDuplicateVoterIdentification));
		assertEquals("The list of voter initial codes must not contain any duplicate voter identifications.", Throwables.getRootCause(exception).getMessage());
	}

	@Test
	void constructWithDuplicateVotingCardIdThrows() {
		final List<VoterInitialCodes> voterInitialCodesWithDuplicateVotingCardId = new ArrayList<>(voterInitialCodesList);
		final VoterInitialCodes newVoterInitialCodes = generateVoterInitialCodes();
		final VoterInitialCodes voterInitialCodesDuplicateVotingCardId = new VoterInitialCodes(newVoterInitialCodes.voterIdentification(),
				voterInitialCodesList.get(0).votingCardId(), newVoterInitialCodes.verificationCardId(), newVoterInitialCodes.startVotingKey(),
				newVoterInitialCodes.extendedAuthenticationFactor(), newVoterInitialCodes.ballotCastingKey());
		voterInitialCodesWithDuplicateVotingCardId.add(voterInitialCodesDuplicateVotingCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, voterInitialCodesWithDuplicateVotingCardId));
		assertEquals("The list of voter initial codes must not contain any duplicate voting card ids.", Throwables.getRootCause(exception).getMessage());
	}

	@Test
	void constructWithDuplicateVerificationCardIdThrows() {
		final List<VoterInitialCodes> voterInitialCodesWithDuplicateVerificationCardId = new ArrayList<>(voterInitialCodesList);
		final VoterInitialCodes newVoterInitialCodes = generateVoterInitialCodes();
		final VoterInitialCodes voterInitialCodesDuplicateVerificationCardId = new VoterInitialCodes(newVoterInitialCodes.voterIdentification(),
				newVoterInitialCodes.votingCardId(), voterInitialCodesList.get(0).verificationCardId(), newVoterInitialCodes.startVotingKey(),
				newVoterInitialCodes.extendedAuthenticationFactor(), newVoterInitialCodes.ballotCastingKey());
		voterInitialCodesWithDuplicateVerificationCardId.add(voterInitialCodesDuplicateVerificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> new VoterInitialCodesPayload(electionEventId, verificationCardSetId, voterInitialCodesWithDuplicateVerificationCardId));
		assertEquals("The list of voter initial codes must not contain any duplicate verification card ids.", Throwables.getRootCause(exception).getMessage());
	}

	private VoterInitialCodes generateVoterInitialCodes() {
		final String voterIdentification = RANDOM.genRandomBase64String(50);
		final String votingCardId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String verificationCardId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String startVotingKey = RANDOM.genRandomBase32String(SVK_LENGTH).toLowerCase(Locale.ENGLISH);
		final String extendedAuthenticationFactor = String.join("", RANDOM.genUniqueDecimalStrings(4, 2));
		final String ballotCastingKey = RANDOM.genUniqueDecimalStrings(BCK_LENGTH, 1).get(0);
		return new VoterInitialCodes(voterIdentification, votingCardId, verificationCardId, startVotingKey, extendedAuthenticationFactor,
				ballotCastingKey);
	}
}
