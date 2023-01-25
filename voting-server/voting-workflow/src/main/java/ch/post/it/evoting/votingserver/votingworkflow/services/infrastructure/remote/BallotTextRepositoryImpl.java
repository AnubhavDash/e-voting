/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotTextRepository;

/**
 * This the implementation of the ballot repository.
 */
@Stateless(name = "vw-BallotTextRepositoryImpl")
public class BallotTextRepositoryImpl implements BallotTextRepository {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotTextRepositoryImpl.class);

	VoteVerificationClient voteVerificationClient;

	@Inject
	private TrackIdInstance trackId;

	@Inject
	BallotTextRepositoryImpl(final VoteVerificationClient voteVerificationClient) {
		this.voteVerificationClient = voteVerificationClient;
	}

	/**
	 * Searches for a ballot texts identified by election event and ballot identifiers. The implementation is a REST Client invoking to an get
	 * operation of a REST web service to obtain the ballot texts for the given parameters.
	 *
	 * @param electionEventId - the identifier of the election event.
	 * @param ballotId        - the identifier of the ballot.
	 * @return a Ballot identified by election event id and ballot id.
	 * @throws ResourceNotFoundException if ballot is not found.
	 */
	@Override
	public String findByElectionEventIdAndBallotId(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		LOGGER.debug("Getting ballot texts. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);

		try {
			final String ballotText = RetrofitConsumer.processResponse(
					voteVerificationClient.findBallotTexts(trackId.getTrackId(), electionEventId, ballotId));
			LOGGER.info("BallotText found. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);
			return ballotText;
		} catch (final ResourceNotFoundException e) {
			LOGGER.error("BallotText not found. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);
			throw e;
		}
	}

}
