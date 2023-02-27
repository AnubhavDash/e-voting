/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification;

import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

public interface BallotDataRepository extends CrudRepository<BallotDataEntity, String> {

	Optional<BallotDataEntity> findByElectionEventIdAndBallotId(final String electionEventId, final String ballotId);

}
