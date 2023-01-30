/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext;

import java.util.Optional;

import javax.ejb.Local;

import ch.post.it.evoting.votingserver.commons.domain.model.BaseRepository;
import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;

@Local
public interface SetupComponentPublicKeysRepository extends BaseRepository<SetupComponentPublicKeysEntity, Long> {

	Optional<SetupComponentPublicKeysEntity> findByElectionEvent(final ElectionEventEntity electionEventEntity);

}
