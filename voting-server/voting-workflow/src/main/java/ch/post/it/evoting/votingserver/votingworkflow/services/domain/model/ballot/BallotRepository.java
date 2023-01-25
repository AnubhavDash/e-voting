/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot;

import javax.ejb.Local;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;

/**
 * Provides operations on the ballot repository.
 */
@Local
public interface BallotRepository {

	/**
	 * Searches for a ballot identified by election event and ballot identifier.
	 *
	 * @param electionEventId - the identifier of the election event.
	 * @param ballotId        - the identifier of the ballot.
	 * @return a Ballot of the tenant identified by election event id and ballot id.
	 * @throws ResourceNotFoundException if ballot is not found.
	 */
	Ballot findByElectionEventIdAndBallotId(String electionEventId, String ballotId) throws ResourceNotFoundException;
}
