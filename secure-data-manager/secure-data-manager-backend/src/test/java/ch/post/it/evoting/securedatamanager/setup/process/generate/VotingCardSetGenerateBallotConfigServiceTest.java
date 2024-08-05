/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.process.generate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.securedatamanager.shared.VotingCardSetServiceTestSpringConfig;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBoxService;
import ch.post.it.evoting.securedatamanager.shared.process.VotingCardSetRepository;
import ch.post.it.evoting.securedatamanager.shared.process.VotingCardSetServiceTestBase;

@ExtendWith(MockitoExtension.class)
@SpringJUnitConfig(VotingCardSetServiceTestSpringConfig.class)
class VotingCardSetGenerateBallotConfigServiceTest extends VotingCardSetServiceTestBase {

	private static final String ELECTION_EVENT_ID = "A3D790FD1AC543F9B0A05CA79A20C9E2";

	@Autowired
	private BallotBoxService ballotBoxService;

	@Autowired
	private VotingCardSetRepository votingCardSetRepository;

	@Autowired
	private VotingCardSetBallotBoxService votingCardSetBallotBoxService;

	static Stream<Arguments> invalidParameters() {
		return Stream.of(
				Arguments.of("", VOTING_CARD_SET_ID),
				Arguments.of(ELECTION_EVENT_ID, "")
		);
	}

	@ParameterizedTest
	@MethodSource("invalidParameters")
	void generateWithInvalidParametersThrows(final String electionEventId, final String votingCardSetId) {
		assertThrows(FailedValidationException.class,
				() -> votingCardSetBallotBoxService.updateBallotBox(electionEventId, votingCardSetId));
	}

	static Stream<Arguments> nullParameters() {
		return Stream.of(
				Arguments.of(null, VOTING_CARD_SET_ID),
				Arguments.of(ELECTION_EVENT_ID, null)
		);
	}

	@ParameterizedTest
	@MethodSource("nullParameters")
	void generateWithNullParametersThrows(final String electionEventId, final String votingCardSetId) {
		assertThrows(NullPointerException.class, () -> votingCardSetBallotBoxService.updateBallotBox(electionEventId, votingCardSetId));
	}

	@Test
	void generateWhenBallotBoxIdIsEmptyFails() {
		when(votingCardSetRepository.getBallotBoxId(VOTING_CARD_SET_ID)).thenReturn("");

		assertThrows(IllegalStateException.class, () -> votingCardSetBallotBoxService.updateBallotBox(ELECTION_EVENT_ID, VOTING_CARD_SET_ID));
	}

	@Test
	void generateSuccessful() {
		when(votingCardSetRepository.getBallotBoxId(VOTING_CARD_SET_ID)).thenReturn(BALLOT_BOX_ID);
		when(ballotBoxService.hasStatus(BALLOT_BOX_ID, BallotBoxStatus.LOCKED)).thenReturn(true);

		assertDoesNotThrow(() -> votingCardSetBallotBoxService.updateBallotBox(ELECTION_EVENT_ID, VOTING_CARD_SET_ID));
	}
}
