/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.configuration.setupvoting;

import java.util.Optional;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import ch.post.it.evoting.votingserver.commons.infrastructure.persistence.BaseRepositoryImpl;

public class VoterAuthenticationDataRepositoryImpl extends BaseRepositoryImpl<VoterAuthenticationDataEntity, Long>
		implements VoterAuthenticationDataRepository {

	@Override
	public Optional<VoterAuthenticationDataEntity> findByElectionEventIdAndCredentialId(final String electionEventId, final String credentialId) {
		final TypedQuery<VoterAuthenticationDataEntity> query = entityManager.createQuery(
				"SELECT e FROM VoterAuthenticationDataEntity e WHERE e.electionEventId = :electionEventId AND e.credentialId = :credentialId",
				VoterAuthenticationDataEntity.class);
		query.setParameter("electionEventId", electionEventId);
		query.setParameter("credentialId", credentialId);

		try {
			return Optional.of(query.getSingleResult());
		} catch (final NoResultException e) {
			return Optional.empty();
		}
	}

}
