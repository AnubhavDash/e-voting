/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.process.generate;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkState;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBoxService;
import ch.post.it.evoting.securedatamanager.shared.process.VotingCardSetRepository;

@Service
@ConditionalOnProperty("role.isSetup")
public class VotingCardSetBallotBoxService {

	private static final Logger LOGGER = LoggerFactory.getLogger(VotingCardSetBallotBoxService.class);

	private final BallotBoxService ballotBoxService;
	private final VotingCardSetRepository votingCardSetRepository;

	public VotingCardSetBallotBoxService(
			final BallotBoxService ballotBoxService,
			final VotingCardSetRepository votingCardSetRepository) {
		this.ballotBoxService = ballotBoxService;
		this.votingCardSetRepository = votingCardSetRepository;
	}

	/**
	 * Updates the needed ballot box.
	 *
	 * @param electionEventId The id of the election event.
	 * @param votingCardSetId The id of the voting card set for which the data is updated.
	 */
	public void updateBallotBox(final String electionEventId, final String votingCardSetId) {

		LOGGER.debug("Updating the ballot box. [electionEventId: {}, votingCardSetId: {}]", electionEventId, votingCardSetId);

		validateUUID(electionEventId);
		validateUUID(votingCardSetId);

		// get ballot box from voting card set repository
		final String ballotBoxId = votingCardSetRepository.getBallotBoxId(votingCardSetId);
		checkState(ballotBoxId != null && !ballotBoxId.isEmpty(),
				"The related ballot box id is not valid. [electionEventId: %s, votingCardSetId: %s]", electionEventId, votingCardSetId);

		// set ballot status to ready
		if (ballotBoxService.hasStatus(ballotBoxId, BallotBoxStatus.LOCKED)) {
			ballotBoxService.updateBallotBoxStatus(ballotBoxId, BallotBoxStatus.READY);
		}

		LOGGER.info("Ballot box updated successfully. [electionEventId: {}, votingCardSetId: {}]", electionEventId, votingCardSetId);
	}
}
