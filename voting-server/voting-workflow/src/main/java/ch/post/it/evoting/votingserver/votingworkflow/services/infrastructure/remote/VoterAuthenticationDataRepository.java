/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;

@Stateless
public class VoterAuthenticationDataRepository {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterAuthenticationDataRepository.class);

	private final VoteVerificationClient voteVerificationClient;

	@Inject
	public VoterAuthenticationDataRepository(final VoteVerificationClient voteVerificationClient) {
		this.voteVerificationClient = voteVerificationClient;
	}

	public SetupComponentVoterAuthenticationData findByElectionEventIdAndCredentialId(final String electionEventId, final String credentialId)
			throws RetrofitException {

		validateUUID(electionEventId);
		checkNotNull(credentialId);

		try {
			return RetrofitConsumer.processResponse(voteVerificationClient.findVoterAuthenticationData(electionEventId, credentialId));
		} catch (final ResourceNotFoundException e) {
			LOGGER.error("Failed to find voter authentication data. [electionEventId: {}, credentialId: {}]", electionEventId, credentialId);
			throw e;
		}
	}

}
