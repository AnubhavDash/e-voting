/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

public interface SetupComponentPublicKeysRepository extends CrudRepository<SetupComponentPublicKeysEntity, Long> {

	@Query("select e from SetupComponentPublicKeysEntity e where e.electionEventEntity.electionEventId = ?1")
	Optional<SetupComponentPublicKeysEntity> findByElectionEventId(final String electionEventId);

}
