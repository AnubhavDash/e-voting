/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotRepository;

/**
 * This the implementation of the ballot repository.
 */
@Stateless(name = "vw-BallotRepositoryImpl")
public class BallotRepositoryImpl implements BallotRepository {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotRepositoryImpl.class);
	private final VoteVerificationClient voteVerificationClient;

	@Inject
	private TrackIdInstance trackId;

	@Inject
	BallotRepositoryImpl(final VoteVerificationClient voteVerificationClient) {
		this.voteVerificationClient = voteVerificationClient;
	}

	/**
	 * Searches for a ballot identified by election event and ballot identifier. The implementation is a REST Client invoking to a get operation of a
	 * REST web service to obtain the ballot for the given parameters.
	 *
	 * @param electionEventId - the identifier of the election event.
	 * @param ballotId        - the identifier of the ballot.
	 * @return a Ballot of the tenant identified by election event id and ballot id.
	 * @throws ResourceNotFoundException if ballot is not found.
	 */
	@Override
	public Ballot findByElectionEventIdAndBallotId(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		LOGGER.debug("Getting ballot. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);

		try {
			final Ballot result = RetrofitConsumer.processResponse(voteVerificationClient.findBallot(trackId.getTrackId(), electionEventId, ballotId));
			LOGGER.info("Ballot found. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);
			return result;
		} catch (final ResourceNotFoundException e) {
			LOGGER.error("Ballot not found. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);
			throw e;
		}
	}

}
