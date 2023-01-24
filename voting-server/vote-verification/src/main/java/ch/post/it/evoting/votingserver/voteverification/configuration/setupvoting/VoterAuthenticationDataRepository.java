/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.configuration.setupvoting;

import java.util.Optional;

import javax.ejb.Local;

import ch.post.it.evoting.votingserver.commons.domain.model.BaseRepository;

@Local
public interface VoterAuthenticationDataRepository extends BaseRepository<VoterAuthenticationDataEntity, Long> {

	/**
	 * Searches for voter authentication data with the given election event id.
	 *
	 * @param electionEventId the election event id.
	 * @param credentialId    the credential id.
	 * @return an entity representing the voter authentication data.
	 */
	Optional<VoterAuthenticationDataEntity> findByElectionEventIdAndCredentialId(final String electionEventId, final String credentialId);

}
