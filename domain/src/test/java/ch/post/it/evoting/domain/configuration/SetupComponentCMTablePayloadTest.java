/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.configuration;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

class SetupComponentCMTablePayloadTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private String electionEventId;
	private String verificationCardSetId;
	private int chunkId;
	private SortedMap<String, String> returnCodesMappingTable;
	CryptoPrimitivesSignature signature;

	@BeforeEach
	void setup() {
		electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		chunkId = SECURE_RANDOM.nextInt(100);
		returnCodesMappingTable = new TreeMap<>();
		signature = new CryptoPrimitivesSignature(RANDOM.genRandomBase64String(100).getBytes(StandardCharsets.UTF_8));
	}

	private static Stream<Arguments> nullArgumentProvider() {
		final String electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final int chunkId = SECURE_RANDOM.nextInt(100);
		final SortedMap<String, String> returnCodesMappingTable = new TreeMap<>();
		final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature(RANDOM.genRandomBase64String(100).getBytes(StandardCharsets.UTF_8));

		return Stream.of(
				Arguments.of(null, verificationCardSetId, chunkId, returnCodesMappingTable, signature),
				Arguments.of(electionEventId, null, chunkId, returnCodesMappingTable, signature),
				Arguments.of(electionEventId, verificationCardSetId, chunkId, null, signature)
		);
	}

	@ParameterizedTest
	@MethodSource("nullArgumentProvider")
	void buildWithNullArgumentsThrows(final String electionEventId, final String verificationCardSetId, final int chunkId,
			final SortedMap<String, String> returnCodesMappingTable, final CryptoPrimitivesSignature signature) {
		final SetupComponentCMTablePayload.Builder builder = new SetupComponentCMTablePayload.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(verificationCardSetId)
				.setChunkId(chunkId)
				.setReturnCodesMappingTable(returnCodesMappingTable)
				.setSignature(signature);
		assertThrows(NullPointerException.class, builder::build);
	}

	@Test
	void buildWithNonUuidArgumentsThrows() {
		final SetupComponentCMTablePayload.Builder builder1 = new SetupComponentCMTablePayload.Builder()
				.setElectionEventId("nonUUID")
				.setVerificationCardSetId(verificationCardSetId)
				.setChunkId(chunkId)
				.setReturnCodesMappingTable(returnCodesMappingTable)
				.setSignature(signature);
		assertThrows(FailedValidationException.class, builder1::build);

		final SetupComponentCMTablePayload.Builder builder2 = new SetupComponentCMTablePayload.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId("nonUUID")
				.setChunkId(chunkId)
				.setReturnCodesMappingTable(returnCodesMappingTable)
				.setSignature(signature);
		assertThrows(FailedValidationException.class, builder2::build);
	}

	@Test
	void buildWithNegativeChunkIdThrows() {
		final SetupComponentCMTablePayload.Builder builder = new SetupComponentCMTablePayload.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(verificationCardSetId)
				.setChunkId(-1)
				.setReturnCodesMappingTable(returnCodesMappingTable)
				.setSignature(signature);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, builder::build);
		assertEquals("The chunkId must be positive.", Throwables.getRootCause(exception).getMessage());
	}
}
