/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.domain.model.ballot;

import javax.ejb.Local;

import ch.post.it.evoting.votingserver.commons.domain.model.BaseRepository;
import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;

/**
 * Provides extra operations on the ballot repository.
 */
@Local
public interface BallotDataRepository extends BaseRepository<BallotDataEntity, String> {

	/**
	 * Searches for a ballot with the given electionEventId and ballotId.
	 *
	 * @param electionEventId - the identifier of the election event.
	 * @param ballotId        - the external identifier of the ballot.
	 * @return an entity representing the ballot.
	 * @throws ResourceNotFoundException if ballot is not found.
	 */
	BallotDataEntity findByElectionEventIdAndBallotId(String electionEventId, String ballotId) throws ResourceNotFoundException;
}
