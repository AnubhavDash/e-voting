/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votermaterial.infrastructure.persistence;

import javax.ejb.Stateless;
import javax.persistence.TypedQuery;

import ch.post.it.evoting.votingserver.commons.infrastructure.persistence.BaseRepositoryImpl;
import ch.post.it.evoting.votingserver.votermaterial.domain.model.credential.Credential;
import ch.post.it.evoting.votingserver.votermaterial.domain.model.credential.CredentialRepository;

/**
 * The implementation of the operations on the credential repository. The implementation uses JPA as data layer to access database.
 */
@Stateless
public class CredentialRepositoryImpl extends BaseRepositoryImpl<Credential, Integer> implements CredentialRepository {

	/* The name of parameter tenant id */
	private static final String PARAMETER_TENANT_ID = "tenantId";

	/* The name of parameter election event id */
	private static final String PARAMETER_ELECTION_EVENT_ID = "electionEventId";

	/* The name of parameter voting card id */
	private static final String PARAMETER_CREDENTIAL_ID = "credentialId";

	@Override
	public boolean hasWithTenantIdElectionEventIdCredentialId(String tenantId, String electionEventId, String credentialId) {
		TypedQuery<Long> query = entityManager.createQuery(
				"SELECT COUNT(c) FROM Credential c WHERE c.tenantId = :tenantId AND c.electionEventId = :electionEventId AND c.credentialId = :credentialId",
				Long.class);
		query.setParameter(PARAMETER_TENANT_ID, tenantId);
		query.setParameter(PARAMETER_ELECTION_EVENT_ID, electionEventId);
		query.setParameter(PARAMETER_CREDENTIAL_ID, credentialId);
		return query.getSingleResult() > 0;
	}
}
