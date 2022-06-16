/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.voting.confirmvote;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.domain.ContextIds;

class ControlComponenthlVCCPayloadTest {

	private static final int LENGTH = 32;
	private static final Random random = RandomFactory.createRandom();

	private final String electionEventId = random.genRandomBase16String(LENGTH).toLowerCase();
	private final String verificationCardSetId = random.genRandomBase16String(LENGTH).toLowerCase();
	private final String verificationCardId = random.genRandomBase16String(LENGTH).toLowerCase();
	private final String hashLongVoteCastCodeShare = random.genRandomBase64String(LENGTH);
	private final String requestId = random.genRandomBase16String(5).toLowerCase();

	@Nested
	@DisplayName("Check constructor validation")
	class CheckConstructor {

		private final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		private final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature("signature".getBytes(StandardCharsets.UTF_8));
		private final Integer nodeId = 1;

		@Test
		@DisplayName("Check null arguments")
		void nullArgs() {

			assertAll(
					() -> assertThrows(NullPointerException.class,
							() -> new ControlComponenthlVCCPayload(null, nodeId, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertThrows(NullPointerException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, null, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertThrows(NullPointerException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, null, requestId, signature)),
					() -> assertThrows(NullPointerException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, hashLongVoteCastCodeShare, null, signature)),
					() -> assertThrows(NullPointerException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, hashLongVoteCastCodeShare, requestId, null))
			);
		}

		@Test
		@DisplayName("Check hashLongVoteCastCodeShare in format Base64")
		void formatBase64() {
			final String validBase64Value = "Ax/6" + "A+2w"; // Valid Base64 2 groups of 4 char in [A-Za-z0-9+/]

			assertAll(
					// We have valid chars and in multiple of 4! OK
					() -> assertDoesNotThrow(
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value, requestId, signature)),

					// Add one char [0-9] -> not multiple of 4! NOK
					() -> assertThrows(IllegalArgumentException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value + "1", requestId, signature)),

					// Add 2 chars: a char [0-9] and one [a-z] -> not multiple of 4! NOK
					() -> assertThrows(IllegalArgumentException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value + "1a", requestId, signature)),

					// Add 3 chars: a char [0-9], one [a-z], and one [A-Z] -> not multiple of 4! NOK
					() -> assertThrows(IllegalArgumentException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value + "1ab", requestId, signature)),

					// Add 2 chars in [0-9] and 2 == as filling -> Is a multiple of 4! OK
					() -> assertDoesNotThrow(
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value + "12==", requestId, signature)),

					// Add 3 chars in [0-9] and 1 = as filling -> Is a multiple of 4! OK
					() -> assertDoesNotThrow(
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, validBase64Value + "123=", requestId, signature)),

					// A genRandomBase64String is OK
					() -> assertDoesNotThrow(
							() -> new ControlComponenthlVCCPayload(contextIds, nodeId, hashLongVoteCastCodeShare, requestId, signature))
			);
		}

		@Test
		@DisplayName("Check nodeIds")
		void nodeIdArgs() {

			assertAll(
					() -> assertThrows(IllegalArgumentException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, 0, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertDoesNotThrow(() -> new ControlComponenthlVCCPayload(contextIds, 1, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertDoesNotThrow(() -> new ControlComponenthlVCCPayload(contextIds, 2, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertDoesNotThrow(() -> new ControlComponenthlVCCPayload(contextIds, 3, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertDoesNotThrow(() -> new ControlComponenthlVCCPayload(contextIds, 4, hashLongVoteCastCodeShare, requestId, signature)),
					() -> assertThrows(IllegalArgumentException.class,
							() -> new ControlComponenthlVCCPayload(contextIds, 5, hashLongVoteCastCodeShare, requestId, signature))
			);
		}
	}

	@Test
	void serialisationDeserialisationCycleWorks() throws IOException {
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final int nodeId = 1;
		final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature("randomSignatureContents".getBytes(StandardCharsets.UTF_8));
		final ControlComponenthlVCCPayload responsePayload = new ControlComponenthlVCCPayload(contextIds,
				nodeId, hashLongVoteCastCodeShare, requestId, signature);
		ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
		final ControlComponenthlVCCPayload responsePayloadCycled = objectMapper.readValue(
				objectMapper.writeValueAsBytes(responsePayload), ControlComponenthlVCCPayload.class);
		assertEquals(responsePayload, responsePayloadCycled);

	}

}
