/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTableUtils.genPrimesMappingTable;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTable;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTableEntry;
import ch.post.it.evoting.evotinglibraries.domain.election.VerificationCardSetContext;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

class VerificationCardSetServiceTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
	private static final GqGroup GQ_GROUP = GroupTestData.getGroupP59();

	private static ElectionEventRepository electionEventRepository;
	private static VerificationCardSetRepository verificationCardSetRepository;
	private static VerificationCardSetService verificationCardSetService;

	private String electionEventId;
	private List<VerificationCardSetContext> verificationCardSetContexts;

	@BeforeAll
	static void setupAll() {
		electionEventRepository = mock(ElectionEventRepository.class);
		final ElectionEventService electionEventService = new ElectionEventService(electionEventRepository);
		verificationCardSetRepository = mock(VerificationCardSetRepository.class);
		verificationCardSetService = new VerificationCardSetService(objectMapper, electionEventService, verificationCardSetRepository);
	}

	@BeforeEach
	void setup() {
		electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardSetContext verificationCardSetContext = generateVerificationCardSetContext();
		verificationCardSetContexts = List.of(verificationCardSetContext);
	}

	@Test
	void saveAllFromContextWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> verificationCardSetService.saveAllFromContext(null, verificationCardSetContexts));
		assertThrows(NullPointerException.class, () -> verificationCardSetService.saveAllFromContext(electionEventId, null));
	}

	@Test
	void saveAllFromContextWithNonUuidThrows() {
		assertThrows(FailedValidationException.class, () -> verificationCardSetService.saveAllFromContext("nonUUID", verificationCardSetContexts));
	}

	@Test
	void saveAllFromContextWithValidArgumentsThrows() {
		final ElectionEventEntity electionEventEntity = new ElectionEventEntity(electionEventId, GQ_GROUP);
		doReturn(Optional.of(electionEventEntity)).when(electionEventRepository).findById(electionEventId);
		assertDoesNotThrow(() -> verificationCardSetService.saveAllFromContext(electionEventId, verificationCardSetContexts));
	}

	@Test
	void getVerificationCardSetEntityWithNullArgumentThrows() {
		assertThrows(NullPointerException.class, () -> verificationCardSetService.getVerificationCardSetEntity(null));
	}

	@Test
	void getVerificationCardSetEntityWithNonUuidThrows() {
		assertThrows(FailedValidationException.class, () -> verificationCardSetService.getVerificationCardSetEntity("nonUUID"));
	}

	@Test
	void getVerificationCardSetEntityWhenEntityPresentReturns() throws JsonProcessingException {
		final VerificationCardSetContext verificationCardSetContext = verificationCardSetContexts.get(0);
		final String verificationCardSetId = verificationCardSetContext.verificationCardSetId();
		final VerificationCardSetEntity verificationCardSetEntity = new VerificationCardSetEntity.Builder()
				.setVerificationCardSetId(verificationCardSetId)
				.setElectionEventEntity(new ElectionEventEntity(electionEventId, GQ_GROUP))
				.setBallotBoxId(verificationCardSetContext.ballotBoxId())
				.setGracePeriod(verificationCardSetContext.gracePeriod())
				.setPrimesMappingTable(verificationCardSetContext.primesMappingTable())
				.setCiSelections(verificationCardSetContext.ciSelections())
				.setListOfWriteInOptions(objectMapper.writeValueAsBytes(verificationCardSetContext.listOfWriteInOptions()))
				.setBallotBoxStartTime(verificationCardSetContext.ballotBoxStartTime())
				.setBallotBoxFinishTime(verificationCardSetContext.ballotBoxFinishTime())
				.setTestBallotBox(verificationCardSetContext.testBallotBox())
				.build();

		doReturn(Optional.of(verificationCardSetEntity)).when(verificationCardSetRepository).findById(verificationCardSetId);
		final VerificationCardSetEntity returnedVerificationCardSetEntity = assertDoesNotThrow(
				() -> verificationCardSetService.getVerificationCardSetEntity(verificationCardSetId));
		assertEquals(verificationCardSetEntity, returnedVerificationCardSetEntity);
	}

	@Test
	void getVerificationCardSetEntityWhenEntityNotPresentThrows() {
		final VerificationCardSetContext verificationCardSetContext = verificationCardSetContexts.get(0);
		final String verificationCardSetId = verificationCardSetContext.verificationCardSetId();
		doReturn(Optional.empty()).when(verificationCardSetRepository).findById(verificationCardSetId);
		final IllegalStateException exception = assertThrows(IllegalStateException.class,
				() -> verificationCardSetService.getVerificationCardSetEntity(verificationCardSetId));
		final String expectedErrorMessage = String.format("Verification card set not found. [verificationCardSetId: %s]", verificationCardSetId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	private static VerificationCardSetContext generateVerificationCardSetContext() {
		final String verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String verificationCardSetAlias = String.join("_", verificationCardSetId, "alias");
		final String verificationCardSetDescription = String.join("_", verificationCardSetId, "description");
		final String ballotBoxId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final LocalDateTime now = LocalDateTime.now();
		final LocalDateTime ballotBoxStartTime = now.minusDays(1);
		final LocalDateTime ballotBoxFinishTime = now.plusWeeks(2);
		final int numberOfWriteInFields = SECURE_RANDOM.nextInt(1, 3);
		final GroupVector<PrimeGqElement, GqGroup> listOfWriteInOptions = PrimeGqElement.PrimeGqElementFactory.getSmallPrimeGroupMembers(GQ_GROUP,
				numberOfWriteInFields);
		final int numberOfVotingCards = SECURE_RANDOM.nextInt(1, 20);
		final int gracePeriod = SECURE_RANDOM.nextInt(0, 901);
		final PrimesMappingTable primesMappingTable = genPrimesMappingTable(GQ_GROUP, 3);
		final int numberOfCiSelections = SECURE_RANDOM.nextInt(1, primesMappingTable.getPTable().size());
		final List<String> ciSelections = primesMappingTable.getPTable().stream()
				.map(PrimesMappingTableEntry::correctnessInformation)
				.limit(numberOfCiSelections)
				.toList();
		return new VerificationCardSetContext(verificationCardSetId, verificationCardSetAlias,
				verificationCardSetDescription, ballotBoxId, ballotBoxStartTime, ballotBoxFinishTime, true,
				numberOfVotingCards, gracePeriod, primesMappingTable, ciSelections, listOfWriteInOptions);
	}
}
