/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.domain.tally.MixDecryptOnlinePayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * Web service to handle the mixing and decrypting in the control components.
 */
@RestController
@RequestMapping("/mo/api/v1/tally/")
public class MixDecryptOnlineResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(MixDecryptOnlineResource.class);

	private final OrchestratorClient orchestratorClient;

	public MixDecryptOnlineResource(final OrchestratorClient orchestratorClient) {
		this.orchestratorClient = orchestratorClient;
	}

	/**
	 * Send a request to the mixing control component nodes for the creation of MixDecryptOnline.
	 *
	 * @param electionEventId the election event the ballot box belongs to
	 * @param ballotBoxId     the identifier of the ballot box
	 */
	@ResponseStatus(HttpStatus.CREATED)
	@PutMapping("/mixonline/electionevent/{electionEventId}/ballotbox/{ballotBoxId}/mix")
	public void createMixDecryptOnline(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_BALLOT_BOX_ID)
			final String ballotBoxId) throws IOException {

		LOGGER.debug("processMixDecryptOnline(electionEventId: {}, ballotBoxId: {})", electionEventId, ballotBoxId);

		orchestratorClient.createMixDecryptOnline(electionEventId, ballotBoxId).execute();
	}

	/**
	 * Send a request to the mixing control component nodes for the creation of MixDecryptOnline.
	 *
	 * @param electionEventId the election event the ballot box belongs to
	 * @param ballotBoxId     the identifier of the ballot box
	 * @return the status of the creation of Mixnet
	 */
	@GetMapping("mixonline/electionevent/{electionEventId}/ballotbox/{ballotBoxId}/status")
	public BallotBoxStatus checkMixDecryptOnlineStatus(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_BALLOT_BOX_ID)
			final String ballotBoxId) {

		LOGGER.debug("getMixDecryptOnlineStatus(electionEventId: {}, ballotBoxId: {})", electionEventId, ballotBoxId);

		try {
			return orchestratorClient.checkMixDecryptOnlineStatus(electionEventId, ballotBoxId).execute().body();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * Get the MixDecryptOnlinePayload from the mixing control component nodes.
	 *
	 * @param electionEventId the election event the ballot box belongs to
	 * @param ballotBoxId     the identifier of the ballot box
	 * @return the Mixnet payload
	 */
	@GetMapping("mixonline/electionevent/{electionEventId}/ballotbox/{ballotBoxId}/download")
	public MixDecryptOnlinePayload downloadMixDecryptOnline(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_BALLOT_BOX_ID)
			final String ballotBoxId) {

		LOGGER.debug("getMixDecryptOnlinePayload(electionEventId: {}, ballotBoxId: {})", electionEventId, ballotBoxId);

		try {
			return orchestratorClient.downloadMixDecryptOnline(electionEventId, ballotBoxId).execute().body();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

}
