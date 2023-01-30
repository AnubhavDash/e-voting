/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.infrastructure.persistence;

import java.util.Optional;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.persistence.BaseRepositoryImpl;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.ElectionEventEntity;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.SetupComponentPublicKeysEntity;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.SetupComponentPublicKeysRepository;

/**
 * Implementation of the repository with JPA
 */
public class SetupComponentPublicKeysRepositoryImpl extends BaseRepositoryImpl<SetupComponentPublicKeysEntity, Long>
		implements SetupComponentPublicKeysRepository {

	@Override
	public Optional<SetupComponentPublicKeysEntity> findByElectionEvent(final ElectionEventEntity electionEventEntity) {
		final TypedQuery<SetupComponentPublicKeysEntity> query = entityManager.createQuery(
				"SELECT a FROM SetupComponentPublicKeysEntity a WHERE a.electionEventEntity = :electionEventEntity",
				SetupComponentPublicKeysEntity.class);
		query.setParameter("electionEventEntity", electionEventEntity);

		try {
			return Optional.of(query.getSingleResult());
		} catch (final NoResultException e) {
			return Optional.empty();
		}
	}
}
