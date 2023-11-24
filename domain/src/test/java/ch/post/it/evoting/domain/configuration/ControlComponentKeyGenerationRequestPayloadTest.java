/*
 * (c) Copyright 2023 Swiss Post Ltd
 */
package ch.post.it.evoting.domain.configuration;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

class ControlComponentKeyGenerationRequestPayloadTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();

	private String electionEventId;
	private GqGroup encryptionParameters;

	@BeforeEach
	void setup() {
		electionEventId = RANDOM.genRandomString(ID_LENGTH, base16Alphabet);
		encryptionParameters = GroupTestData.getGqGroup();
	}

	@Test
	void constructWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> new ControlComponentKeyGenerationRequestPayload(null, encryptionParameters));
		assertThrows(NullPointerException.class, () -> new ControlComponentKeyGenerationRequestPayload(electionEventId, null));
	}

	@Test
	void constructWithNonUuidThrows() {
		assertThrows(FailedValidationException.class, () -> new ControlComponentKeyGenerationRequestPayload("nonUUID", encryptionParameters));
	}

	@Test
	void constructWithValidInputCreatesPayload() {
		final ControlComponentKeyGenerationRequestPayload payload = assertDoesNotThrow(
				() -> new ControlComponentKeyGenerationRequestPayload(electionEventId, encryptionParameters));
		assertEquals(electionEventId, payload.electionEventId());
		assertEquals(encryptionParameters, payload.encryptionParameters());
	}
}
