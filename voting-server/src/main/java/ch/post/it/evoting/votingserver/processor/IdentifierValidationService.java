/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.evotinglibraries.domain.common.ContextIds;

@Service
public class IdentifierValidationService {

	private final BallotDataService ballotDataService;
	private final VerificationCardService verificationCardService;

	public IdentifierValidationService(final BallotDataService ballotDataService, final VerificationCardService verificationCardService) {
		this.ballotDataService = ballotDataService;
		this.verificationCardService = verificationCardService;
	}

	/**
	 * Validates that the given ballot ID corresponds to the given election event ID.
	 *
	 * @param electionEventId the identifier of the election event. Must be a valid UUID.
	 * @param ballotId        the identifier of the ballot. Must be a valid UUID.
	 * @throws NullPointerException      if any of the IDs is null.
	 * @throws FailedValidationException if any of the IDs is not a valid UUID.
	 * @throws IllegalStateException     if the ballot ID does not exist in the database for the given election event ID.
	 */
	@Transactional
	public void validateBallotId(final String electionEventId, final String ballotId) {
		validateUUID(electionEventId);
		validateUUID(ballotId);
		ballotDataService.findBallotByElectionEventIdAndBallotId(electionEventId, ballotId);
	}

	/**
	 * Validates that the given context ids are stored in the database
	 *
	 * @param contextIds the context ids to be validated. Must be non-null.
	 */
	@Transactional
	public void validateContextIds(final ContextIds contextIds) {
		checkNotNull(contextIds);

		final String electionEventId = contextIds.electionEventId();
		final String verificationCardSetId = contextIds.verificationCardSetId();
		final String verificationCardId = contextIds.verificationCardId();

		// Check for the existence of the electionEventId, verificationCardSetId and verificationCardId
		final VerificationCardEntity verificationCardEntity = verificationCardService.getVerificationCardEntity(verificationCardId);
		final VerificationCardSetEntity verificationCardSetEntity = verificationCardEntity.getVerificationCardSetEntity();
		final ElectionEventEntity electionEventEntity = verificationCardSetEntity.getElectionEventEntity();

		checkArgument(electionEventEntity.getElectionEventId().equals(electionEventId),
				"Verification card set and election event are not consistent. [verificationCardSetId: %s, electionEventId: %s]",
				verificationCardSetId, electionEventId);
		checkArgument(verificationCardSetEntity.getVerificationCardSetId().equals(verificationCardSetId),
				"Verification card and verification card set are not consistent. [verificationCardId: %s, verificationCardSetId: %s]",
				verificationCardId, verificationCardSetId);
	}
}
