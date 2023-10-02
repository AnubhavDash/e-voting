/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.evotinglibraries.domain.common.ContextIds;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTable;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTableEntry;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.votingserver.processor.voting.CredentialIdNotFoundException;

@DisplayName("IdentifierValidationService calling")
class IdentifierValidationServiceTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static IdentifierValidationService identifierValidationService;
	private static VerificationCardRepository verificationCardRepository;
	private String electionEventId;
	private String verificationCardSetId;
	private String verificationCardId;
	private String credentialId;

	@BeforeAll
	static void setupAll() {
		verificationCardRepository = mock(VerificationCardRepository.class);
		final VerificationCardStateRepository verificationCardStateRepository = mock(VerificationCardStateRepository.class);
		final VerificationCardStateService verificationCardStateService = new VerificationCardStateService(verificationCardStateRepository);
		final VerificationCardService verificationCardService = new VerificationCardService(verificationCardRepository, verificationCardStateService,
				5);
		identifierValidationService = new IdentifierValidationService(verificationCardService);
	}

	@BeforeEach
	void setup() {
		reset(verificationCardRepository);
		electionEventId = RANDOM.genRandomBase16String(ID_LENGTH);
		credentialId = RANDOM.genRandomBase16String(ID_LENGTH);
		verificationCardSetId = RANDOM.genRandomBase16String(ID_LENGTH);
		verificationCardId = RANDOM.genRandomBase16String(ID_LENGTH);
	}

	@Test
	@DisplayName("validateCredentialId with null arguments throws a NullPointerException")
	void validateCredentialIdWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> identifierValidationService.validateCredentialId(null, credentialId));
		assertThrows(NullPointerException.class, () -> identifierValidationService.validateCredentialId(electionEventId, null));
	}

	@Test
	@DisplayName("validateCredentialId with non UUID arguments throws a FailedValidationException")
	void validateCredentialIdWithNonUuidArgumentsThrows() {
		final String nonUuid = "This is not a UUID";
		assertThrows(FailedValidationException.class, () -> identifierValidationService.validateCredentialId(nonUuid, credentialId));
		assertThrows(FailedValidationException.class, () -> identifierValidationService.validateCredentialId(electionEventId, nonUuid));
	}

	@Test
	@DisplayName("validateCredentialId when verification card not found for credential ID then throws a CredentialIdNotFoundException")
	void validateCredentialIdWhenVerificationCardNotFoundThrows() {
		when(verificationCardRepository.findByCredentialId(credentialId)).thenReturn(Optional.empty());
		final CredentialIdNotFoundException exception = assertThrows(CredentialIdNotFoundException.class,
				() -> identifierValidationService.validateCredentialId(electionEventId, credentialId));
		final String expectedMessage = String.format("No verification card found for given credentialId. [electionEventId: %s, credentialId: %s]",
				electionEventId,
				credentialId);
		assertEquals(expectedMessage, exception.getMessage());
	}

	@Test
	@DisplayName("validateCredentialId when verification card with different election event ID found for credential ID then throws an IllegalArgumentException")
	void validateCredentialIdWhenVerificationCardWithDifferentElectionEventIdFoundThrows() {
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(credentialId);
		when(verificationCardRepository.findByCredentialId(credentialId)).thenReturn(Optional.of(verificationCardEntity));

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateCredentialId(electionEventId, credentialId));
		final String expectedMessage = String.format("Election event and credential id are not consistent. [electionEventId: %s, credentialId: %s",
				electionEventId, credentialId);
		assertEquals(expectedMessage, exception.getMessage());
	}

	@Test
	@DisplayName("validateCredentialId when election event ID and credential ID are consistent then does not throw")
	void validateCredentialIdWhenElectionEventIdAndCredentialIdConsistentDoesNotThrow() {
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(electionEventId, verificationCardSetId, credentialId);
		when(verificationCardRepository.findByCredentialId(credentialId)).thenReturn(Optional.of(verificationCardEntity));

		assertDoesNotThrow(() -> identifierValidationService.validateCredentialId(electionEventId, credentialId));
	}

	@Test
	@DisplayName("validateContextIdsAndCredentialId with null arguments throws a NullPointerException")
	void validateContextIdsAndCredentialIdWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> identifierValidationService.validateContextIdsAndCredentialId(null, credentialId));
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		assertThrows(NullPointerException.class, () -> identifierValidationService.validateContextIdsAndCredentialId(contextIds, null));
	}

	@Test
	@DisplayName("validateContextIdsAndCredentialId with non UUID arguments throws a FailedValidationException")
	void validateContextIdsAndCredentialIdWithNonUuidArgumentsThrows() {
		final String nonUuid = "This is not a UUID";
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		assertThrows(FailedValidationException.class, () -> identifierValidationService.validateContextIdsAndCredentialId(contextIds, nonUuid));
	}

	@Test
	@DisplayName("validateContextIdsAndCredentialId with inconsistent election event id and verification card set id throws an IllegalArgumentException")
	void validateContextIdsAndCredentialIdWithInconsistentElectionEventIdAndVerificationCardSetIdThrows() {
		final String differentElectionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(differentElectionEventId, verificationCardSetId, credentialId);
		doReturn(Optional.of(verificationCardEntity)).when(verificationCardRepository).findById(verificationCardId);
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateContextIdsAndCredentialId(contextIds, credentialId));
		final String expectedErrorMessage = String.format(
				"Verification card set and election event are not consistent. [verificationCardSetId: %s, electionEventId: %s]",
				verificationCardSetId, electionEventId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("validateContextIdsAndCredentialId with inconsistent verification card set id and verification card id throws an IllegalArgumentException")
	void validateContextIdsAndCredentialIdWithInconsistentVerificationCardSetIdAndVerificationCardIdThrows() {
		final String differentVerificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(electionEventId, differentVerificationCardSetId,
				credentialId);
		doReturn(Optional.of(verificationCardEntity)).when(verificationCardRepository).findById(verificationCardId);
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateContextIdsAndCredentialId(contextIds, credentialId));
		final String expectedErrorMessage = String.format(
				"Verification card and verification card set are not consistent. [verificationCardId: %s, verificationCardSetId: %s]",
				verificationCardId, verificationCardSetId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("validateContextIdsAndCredentialId with inconsistent credential id throws an IllegalArgumentException")
	void validateContextIdsAndCredentialIdWithInconsistentCredentialIdThrows() {
		final String differentCredentialId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(electionEventId, verificationCardSetId,
				differentCredentialId);
		doReturn(Optional.of(verificationCardEntity)).when(verificationCardRepository).findById(verificationCardId);
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateContextIdsAndCredentialId(contextIds, credentialId));
		final String expectedErrorMessage = String.format(
				"Verification card id and credential id are not consistent. [verificationCardId: %s, credentialId: %s]", verificationCardId,
				credentialId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("validateContextIds with null argument throws a NullPointerException")
	void validateContextIdsWithNullArgumentThrows() {
		assertThrows(NullPointerException.class, () -> identifierValidationService.validateContextIds(null));
	}

	@Test
	@DisplayName("validateContextIds with inconsistent election event id and verification card set id throws an IllegalArgumentException")
	void validateContextIdsWithInconsistentElectionEventIdAndVerificationCardSetIdThrows() {
		final String differentElectionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(differentElectionEventId, verificationCardSetId, credentialId);
		doReturn(Optional.of(verificationCardEntity)).when(verificationCardRepository).findById(verificationCardId);
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateContextIds(contextIds));
		final String expectedErrorMessage = String.format(
				"Verification card set and election event are not consistent. [verificationCardSetId: %s, electionEventId: %s]",
				verificationCardSetId, electionEventId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("validateContextIds with inconsistent verification card set id and verification card id throws an IllegalArgumentException")
	void validateContextIdsWithInconsistentVerificationCardSetIdAndVerificationCardIdThrows() {
		final String differentVerificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final VerificationCardEntity verificationCardEntity = genVerificationCardEntity(electionEventId, differentVerificationCardSetId,
				credentialId);
		doReturn(Optional.of(verificationCardEntity)).when(verificationCardRepository).findById(verificationCardId);
		final ContextIds contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> identifierValidationService.validateContextIds(contextIds));
		final String expectedErrorMessage = String.format(
				"Verification card and verification card set are not consistent. [verificationCardId: %s, verificationCardSetId: %s]",
				verificationCardId, verificationCardSetId);
		assertEquals(expectedErrorMessage, Throwables.getRootCause(exception).getMessage());
	}

	private VerificationCardEntity genVerificationCardEntity(final String electionEventId, final String verificationCardSetId, final String credentialId) {
		final String verificationCardId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String votingCardSetId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String ballotBoxId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String ballotId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String votingCardId = RANDOM.genRandomBase16String(ID_LENGTH);
		final GqGroup encryptionGroup = GroupTestData.getLargeGqGroup();
		final ElectionEventEntity electionEventEntity = new ElectionEventEntity(electionEventId, encryptionGroup);
		final LocalDateTime ballotBoxStartTime = LocalDateTime.now().minusDays(1);
		final LocalDateTime ballotBoxFinishTime = LocalDateTime.now().plusDays(1);
		final GroupVector<PrimeGqElement, GqGroup> smallPrimeGroupMembers = PrimeGqElement.PrimeGqElementFactory.getSmallPrimeGroupMembers(
				encryptionGroup, 2);
		final PrimesMappingTable primesMappingTable = PrimesMappingTable.from(
				List.of(new PrimesMappingTableEntry("actualVotingOption", smallPrimeGroupMembers.get(0), "semantic",
								"correctnessInformation"),
						new PrimesMappingTableEntry("actualVotingOption2", smallPrimeGroupMembers.get(1), "semantic2",
								"correctnessInformation2")
				));

		final List<String> ciSelections = List.of(primesMappingTable.getCiVotingOptions().get(0));

		final VerificationCardSetEntity verificationCardSetEntity = new VerificationCardSetEntity.Builder()
				.setVerificationCardSetId(verificationCardSetId)
				.setElectionEventEntity(electionEventEntity)
				.setBallotBoxId(ballotBoxId)
				.setGracePeriod(900)
				.setPrimesMappingTable(primesMappingTable)
				.setCiSelections(ciSelections)
				.setListOfWriteInOptions(new byte[] { 5, 17, 31, 43 })
				.setBallotBoxStartTime(ballotBoxStartTime)
				.setBallotBoxFinishTime(ballotBoxFinishTime)
				.setTestBallotBox(true).build();

		final SetupComponentVoterAuthenticationData voterAuthenticationData = new SetupComponentVoterAuthenticationData(electionEventId,
				verificationCardSetId, votingCardSetId, ballotBoxId, ballotId, verificationCardId, votingCardId, credentialId,
				RANDOM.genRandomBase64String(44));
		final VerificationCardStateEntity verificationCardStateEntity = new VerificationCardStateEntity(verificationCardId);
		return new VerificationCardEntity(verificationCardId, verificationCardSetEntity, credentialId,
				votingCardId, voterAuthenticationData, verificationCardStateEntity);
	}

	private VerificationCardEntity genVerificationCardEntity(final String credentialId) {
		final String electionEventId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String verificationCardSetId = RANDOM.genRandomBase16String(ID_LENGTH);
		return genVerificationCardEntity(electionEventId, verificationCardSetId, credentialId);
	}
}
