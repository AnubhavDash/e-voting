/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ZqGroupGenerator;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ExponentiationProof;
import ch.post.it.evoting.domain.configuration.setupvoting.ComputingStatus;
import ch.post.it.evoting.evotinglibraries.domain.election.CorrectnessInformation;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeShare;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationData;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.votingserver.orchestrator.voting.BroadcastCommandProducer;

@DisplayName("EncryptedLongReturnCodeSharesService calling")
class EncryptedLongReturnCodeSharesServiceTest {

	private static final Random RANDOM = RandomFactory.createRandom();

	private static BroadcastCommandProducer broadcastCommandProducer;
	private static ObjectMapper objectMapper;
	private static EncLongCodeShareRepository encLongCodeShareRepository;
	private static EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService;

	private String electionEventId;
	private String verificationCardSetId;
	private int chunkId;
	private int chunkCount;
	private SetupComponentVerificationDataPayload setupComponentVerificationDataPayload;

	@BeforeAll
	static void setupAll() {
		broadcastCommandProducer = mock(BroadcastCommandProducer.class);
		doNothing().when(broadcastCommandProducer).sendMessagesAndForget(any());
		objectMapper = DomainObjectMapper.getNewInstance();
		encLongCodeShareRepository = mock(EncLongCodeShareRepository.class);
		encryptedLongReturnCodeSharesService = new EncryptedLongReturnCodeSharesService(broadcastCommandProducer, objectMapper,
				encLongCodeShareRepository);
	}

	@BeforeEach
	void setup() {
		reset(encLongCodeShareRepository);

		electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		chunkId = 0;
		chunkCount = 5;
		final List<String> partialChoiceReturnCodes = Stream.generate(() -> RANDOM.genRandomBase64String(4)).limit(5).toList();
		final GqGroup gqGroup = GroupTestData.getGqGroup();
		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(gqGroup);
		final String verificationCardId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final ElGamalMultiRecipientCiphertext encryptedHashedSquaredConfirmationKey = elGamalGenerator.genRandomCiphertext(1);
		final ElGamalMultiRecipientCiphertext encryptedHashedSquaredPartialChoiceReturnCodes = elGamalGenerator.genRandomCiphertext(5);
		final ElGamalMultiRecipientPublicKey verificationCardPublicKey = elGamalGenerator.genRandomPublicKey(1);
		final SetupComponentVerificationData setupComponentVerificationData = new SetupComponentVerificationData(verificationCardId,
				verificationCardPublicKey, encryptedHashedSquaredPartialChoiceReturnCodes, encryptedHashedSquaredConfirmationKey);
		final List<CorrectnessInformation> correctnessInformationList = List.of(new CorrectnessInformation("question1", 1, 5, List.of()));
		setupComponentVerificationDataPayload = new SetupComponentVerificationDataPayload(electionEventId, verificationCardSetId,
				partialChoiceReturnCodes, chunkId, gqGroup, List.of(setupComponentVerificationData));
	}

	@DisplayName("computeGenEncLongCodeShares with null arguments throws a NullPointerException")
	@Test
	void computeGenEncLongCodeSharesWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(null, verificationCardSetId, chunkId,
						setupComponentVerificationDataPayload));
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, null, chunkId,
						setupComponentVerificationDataPayload));
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, verificationCardSetId, chunkId, null));
	}

	@DisplayName("computeGenEncLongCodeShares with non UUID arguments throws a FailedValidationException")
	@Test
	void computeGenEncLongCodeSharesWithNonUuidArgumentsThrows() {
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares("nonUUID", verificationCardSetId, chunkId,
						setupComponentVerificationDataPayload));
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, "nonUUID", chunkId,
						setupComponentVerificationDataPayload));
	}

	@DisplayName("computeGenEncLongCodeShares with chunk id smaller than zero throws an IllegalArgumentException")
	@Test
	void computeGenEncLongCodeSharesWithChunkIdSmallerZeroThrows() {
		assertThrows(IllegalArgumentException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, verificationCardSetId, -1,
						setupComponentVerificationDataPayload));
	}

	@DisplayName("computeGenEncLongCodeShares with election event id different from setup component verification data throws an IllegalArgumentException")
	@Test
	void computeGenEncLongCodeSharesWithInconsistentElectionEventIdThrows() {
		final String otherElectionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		assertThrows(IllegalArgumentException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(otherElectionEventId, verificationCardSetId, -1,
						setupComponentVerificationDataPayload));
	}

	@DisplayName("computeGenEncLongCodeShares with verification card set id different from setup component verification data throws an IllegalArgumentException")
	@Test
	void computeGenEncLongCodeSharesWithInconsistentVerificationCardSetIdThrows() {
		final String otherVerificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		assertThrows(IllegalArgumentException.class,
				() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, otherVerificationCardSetId, -1,
						setupComponentVerificationDataPayload));
	}

	@DisplayName("computeGenEncLongCodeShares with valid arguments does not throw")
	@Test
	void computeGenEncLongCodeSharesWithValidArgumentsDoesNotThrow() {
		assertDoesNotThrow(() -> encryptedLongReturnCodeSharesService.computeGenEncLongCodeShares(electionEventId, verificationCardSetId, chunkId,
				setupComponentVerificationDataPayload));
		verify(broadcastCommandProducer, times(1)).sendMessagesAndForget(any());
	}

	@DisplayName("getEncLongCodeShares with null arguments throws a NullPointerException")
	@Test
	void getEncLongCodeSharesWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(null, verificationCardSetId, chunkId));
		assertThrows(NullPointerException.class, () -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(electionEventId, null, chunkId));
	}

	@DisplayName("getEncLongCodeShares with non UUID arguments throws a FailedValidationException")
	@Test
	void getEncLongCodeSharesWithNonUuidArgumentsThrows() {
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares("nonUUID", verificationCardSetId, chunkId));
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(electionEventId, "nonUUID", chunkId));
	}

	@DisplayName("getEncLongCodeShares with chunk id smaller than zero throws an IllegalArgumentException")
	@Test
	void getEncLongCodeSharesWithChunkIdSmallerZeroThrows() {
		assertThrows(IllegalArgumentException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(electionEventId, verificationCardSetId, -1));
	}

	@DisplayName("getEncLongCodeShares when the number of GenEncLongCodeShares is not a multiple of the number of control components throws an IllegalStateException")
	@Test
	void getEncLongCodeSharesWithBadNumberOfGenEncLongCodeSharesThrows() {
		final List<EncLongCodeShareEntity> encLongCodeShareEntities = List.of(mock(EncLongCodeShareEntity.class));
		doReturn(encLongCodeShareEntities).when(encLongCodeShareRepository)
				.findByElectionEventIdAndVerificationCardSetIdAndChunkId(electionEventId, verificationCardSetId, chunkId);
		final IllegalStateException exception = assertThrows(IllegalStateException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(electionEventId, verificationCardSetId, chunkId));
		final String expectedErrorMessage = "The number of enc long code shares doesn't match the number of nodes. [numberOfEncLongCodeShares: 1, numberOfControlComponents: 4]";
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	@DisplayName("getEncLongCodeShares with valid input returns list of ControlComponentCodeSharesPayloads")
	@Test
	void getEncLongCodeSharesWithValidInputReturnsControlComponentCodeSharesPayloads() throws IOException {
		final GqGroup gqGroup = GroupTestData.getGqGroup();
		final List<EncLongCodeShareEntity> encLongCodeShareEntities = IntStream.rangeClosed(1, 4)
				.mapToObj(nodeId -> {
					final List<ControlComponentCodeShare> controlComponentCodeShares = Stream.generate(() -> createControlComponentCodeShare(gqGroup))
							.limit(5)
							.toList();
					final CryptoPrimitivesSignature payloadSignature = new CryptoPrimitivesSignature(new byte[] { 0b0101010 });
					final ControlComponentCodeSharesPayload controlComponentCodeSharesPayload = new ControlComponentCodeSharesPayload(electionEventId,
							verificationCardSetId, chunkId, gqGroup, controlComponentCodeShares, nodeId, payloadSignature);
					try {
						return new EncLongCodeShareEntity(electionEventId, verificationCardSetId, chunkId, nodeId,
								objectMapper.writeValueAsBytes(controlComponentCodeSharesPayload));
					} catch (JsonProcessingException e) {
						throw new RuntimeException(e);
					}
				})
				.toList();
		doReturn(encLongCodeShareEntities).when(encLongCodeShareRepository)
				.findByElectionEventIdAndVerificationCardSetIdAndChunkId(electionEventId, verificationCardSetId, chunkId);

		final List<ControlComponentCodeSharesPayload> controlComponentCodeSharesPayloads = assertDoesNotThrow(
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeShares(electionEventId, verificationCardSetId, chunkId));
		assertEquals(encLongCodeShareEntities.size(), controlComponentCodeSharesPayloads.size());
		for (int i = 0; i < controlComponentCodeSharesPayloads.size(); i++) {
			final ControlComponentCodeSharesPayload expectedPayload = objectMapper.readValue(
					encLongCodeShareEntities.get(i).getEncLongCodeShare(), ControlComponentCodeSharesPayload.class);
			assertEquals(expectedPayload, controlComponentCodeSharesPayloads.get(i));
		}
	}

	@DisplayName("getEncLongCodeSharesComputingStatus with null arguments throws a NullPointerException")
	@Test
	void getEncLongCodeSharesComputingStatusWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(null, verificationCardSetId, chunkCount));
		assertThrows(NullPointerException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, null, chunkCount));
	}

	@DisplayName("getEncLongCodeSharesComputingStatus with non UUID arguments throws a FailedValidationException")
	@Test
	void getEncLongCodeSharesComputingStatusWithNonUuidArgumentsThrows() {
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus("nonUUID", verificationCardSetId, chunkCount));
		assertThrows(FailedValidationException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, "nonUUID", chunkCount));
	}

	@DisplayName("getEncLongCodeSharesComputingStatus with chunk id smaller than zero throws an IllegalArgumentException")
	@Test
	void getEncLongCodeSharesComputingStatusWithChunkCountSmallerZeroThrows() {
		assertThrows(IllegalArgumentException.class,
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, verificationCardSetId, -1));
	}

	@DisplayName("getEncLongCodeSharesComputingStatus when actual count is smaller than expected count returns COMPUTING")
	@Test
	void getEncLongCodeSharesComputingStatusWhenActualCountSmallerThanExpectedCountReturnsComputing() {
		doReturn(19L).when(encLongCodeShareRepository).countByElectionEventIdAndVerificationCardSetId(electionEventId, verificationCardSetId);
		final ComputingStatus computingStatus = assertDoesNotThrow(
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, verificationCardSetId, chunkCount));
		assertEquals(ComputingStatus.COMPUTING, computingStatus);
	}

	@DisplayName("getEncLongCodeSharesComputingStatus when actual count is equal to expected count returns COMPUTED")
	@Test
	void getEncLongCodeSharesComputingStatusWhenActualCountEqualToExpectedCountReturnsComputed() {
		doReturn(20L).when(encLongCodeShareRepository).countByElectionEventIdAndVerificationCardSetId(electionEventId, verificationCardSetId);
		final ComputingStatus computingStatus = assertDoesNotThrow(
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, verificationCardSetId, chunkCount));
		assertEquals(ComputingStatus.COMPUTED, computingStatus);
	}

	@DisplayName("getEncLongCodeSharesComputingStatus when actual count is greater than expected count returns COMPUTING_ERROR")
	@Test
	void getEncLongCodeSharesComputingStatusWhenActualCountGreaterThanExpectedCountReturnsComputingError() {
		doReturn(21L).when(encLongCodeShareRepository).countByElectionEventIdAndVerificationCardSetId(electionEventId, verificationCardSetId);
		final ComputingStatus computingStatus = assertDoesNotThrow(
				() -> encryptedLongReturnCodeSharesService.getEncLongCodeSharesComputingStatus(electionEventId, verificationCardSetId, chunkCount));
		assertEquals(ComputingStatus.COMPUTING_ERROR, computingStatus);
	}

	private ControlComponentCodeShare createControlComponentCodeShare(final GqGroup gqGroup) {
		final String verificationCardId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final ZqGroup zqGroup = ZqGroup.sameOrderAs(gqGroup);
		final ZqGroupGenerator zqGroupGenerator = new ZqGroupGenerator(zqGroup);
		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(gqGroup);
		final ElGamalMultiRecipientPublicKey voterChoiceReturnCodeGenerationPublicKey = elGamalGenerator.genRandomPublicKey(1);
		final ElGamalMultiRecipientPublicKey voterVoteCastReturnCodeGenerationPublicKey = elGamalGenerator.genRandomPublicKey(1);
		final ElGamalMultiRecipientCiphertext exponentiatedEncryptedPartialChoiceReturnCodes = elGamalGenerator.genRandomCiphertext(1);
		final ExponentiationProof encryptedPartialChoiceReturnCodeExponentiationProof = new ExponentiationProof(
				zqGroupGenerator.genRandomZqElementMember(),
				zqGroupGenerator.genRandomZqElementMember());
		final ElGamalMultiRecipientCiphertext exponentiatedEncryptedConfirmationKey = elGamalGenerator.genRandomCiphertext(1);
		final ExponentiationProof encryptedConfirmationKeyExponentiationProof = new ExponentiationProof(zqGroupGenerator.genRandomZqElementMember(),
				zqGroupGenerator.genRandomZqElementMember());
		return new ControlComponentCodeShare(verificationCardId, voterChoiceReturnCodeGenerationPublicKey, voterVoteCastReturnCodeGenerationPublicKey,
				exponentiatedEncryptedPartialChoiceReturnCodes, exponentiatedEncryptedConfirmationKey,
				encryptedPartialChoiceReturnCodeExponentiationProof, encryptedConfirmationKeyExponentiationProof);
	}
}
