/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votermaterial.domain.model.credential;

import javax.ejb.Local;

import ch.post.it.evoting.votingserver.commons.domain.model.BaseRepository;

/**
 * Provides operations on the credential repository.
 */
@Local
public interface CredentialRepository extends BaseRepository<Credential, Integer> {

	/**
	 * Returns whether a credential data exists for given tenant, election event and credential identifier.
	 *
	 * @param tenantId        - the tenant identifier
	 * @param electionEventId - the election event identifier
	 * @param credentialId    - the credential identifier
	 * @return the credential data exists.
	 */
	boolean hasWithTenantIdElectionEventIdCredentialId(String tenantId, String electionEventId, String credentialId);
}
