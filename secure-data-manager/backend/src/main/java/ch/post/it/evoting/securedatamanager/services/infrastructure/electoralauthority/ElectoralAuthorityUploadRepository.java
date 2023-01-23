/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.infrastructure.electoralauthority;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.securedatamanager.services.infrastructure.clients.VoteVerificationClient;

/**
 * Implements the repository for electoral authority uploadDataInContext.
 */
@Repository
public class ElectoralAuthorityUploadRepository {
	private static final Logger LOGGER = LoggerFactory.getLogger(ElectoralAuthorityUploadRepository.class);

	private static final String VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE = "The voting-portal connection is not enabled.";

	private final VoteVerificationClient voteVerificationClient;

	private final boolean isVotingPortalEnabled;

	public ElectoralAuthorityUploadRepository(
			final VoteVerificationClient voteVerificationClient,
			@Value("${voting.portal.enabled}")
			final boolean isVotingPortalEnabled) {

		this.voteVerificationClient = voteVerificationClient;
		this.isVotingPortalEnabled = isVotingPortalEnabled;
	}

	/**
	 * Uploads the election event context payload to the vote verification.
	 *
	 * @param electionEventContextPayload the election event context payload to upload. Must be non-null.
	 * @return true if the upload was successful, false otherwise.
	 * @throws NullPointerException if the election event context payload is null.
	 */
	public boolean uploadElectionEventContextData(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);

		checkState(isVotingPortalEnabled, VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE);

		final String electionEventId = electionEventContextPayload.getElectionEventContext().electionEventId();
		final retrofit2.Response<Void> response;
		try {
			response = voteVerificationClient.uploadElectionEventContext(electionEventId, electionEventContextPayload).execute();
			LOGGER.info("Election event context data uploaded. [electionEventId: {}]", electionEventId);
		} catch (final IOException e) {
			throw new UncheckedIOException("Failed to communicate with vote verification.", e);
		}

		return response.isSuccessful();
	}

	/**
	 * Uploads the setup component public keys payload to the vote verification.
	 *
	 * @param setupComponentPublicKeysPayload the setup component public keys payload to upload. Must be non-null.
	 * @return true if the upload was successful, false otherwise.
	 * @throws NullPointerException if the setup component public keys payload is null.
	 */
	public boolean uploadSetupComponentPublicKeysData(final SetupComponentPublicKeysPayload setupComponentPublicKeysPayload) {
		checkNotNull(setupComponentPublicKeysPayload);

		checkState(isVotingPortalEnabled, VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE);

		final String electionEventId = setupComponentPublicKeysPayload.getElectionEventId();
		final retrofit2.Response<Void> response;
		try {
			response = voteVerificationClient.uploadSetupComponentPublicKeys(electionEventId, setupComponentPublicKeysPayload).execute();
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to communicate with vote verification.", e);
		}

		return response.isSuccessful();
	}

}
