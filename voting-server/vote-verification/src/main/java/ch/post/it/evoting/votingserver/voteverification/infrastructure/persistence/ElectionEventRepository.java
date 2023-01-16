/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.infrastructure.persistence;

import java.util.Optional;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import ch.post.it.evoting.votingserver.commons.infrastructure.persistence.BaseRepositoryImpl;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.ElectionEventEntity;

/**
 * Implementation of the repository with JPA
 */
public class ElectionEventRepository extends BaseRepositoryImpl<ElectionEventEntity, Integer> {

	public Optional<ElectionEventEntity> findByElectionEventId(final String electionEventId) {
		final TypedQuery<ElectionEventEntity> query = entityManager.createQuery(
				"SELECT a FROM ElectionEventEntity a WHERE a.electionEventId = :electionEventId", ElectionEventEntity.class);
		query.setParameter("electionEventId", electionEventId);

		try {
			return Optional.of(query.getSingleResult());
		} catch (final NoResultException e) {
			return Optional.empty();
		}
	}
}