/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import java.io.IOException;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.cryptoprimitives.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SetupComponentVerificationDataPayload;
import ch.post.it.evoting.domain.configuration.setupvoting.ComputingStatus;
import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("/mo")
public class GenEncLongCodeSharesResource {

	private final OrchestratorClient orchestratorClient;

	public GenEncLongCodeSharesResource(final OrchestratorClient orchestratorClient) {
		this.orchestratorClient = orchestratorClient;
	}

	@PutMapping("api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunk/{chunkId}/computegenenclongcodeshares")
	public void computeGenEncLongCodeShares(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathVariable(Constants.PARAMETER_VALUE_CHUNK_ID)
			final int chunkId,
			@RequestBody
			final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) throws IOException {

		orchestratorClient.computeGenEncLongCodeShares(electionEventId, verificationCardSetId, chunkId,
				setupComponentVerificationDataPayload).execute();
	}

	@GetMapping("api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunkcount/{chunkCount}/status")
	public ComputingStatus checkGenEncLongCodeSharesStatus(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathVariable(Constants.PARAMETER_VALUE_CHUNK_COUNT)
			final int chunkCount) throws IOException {

		return orchestratorClient.checkGenEncLongCodeSharesStatus(electionEventId, verificationCardSetId, chunkCount).execute().body();
	}

	@GetMapping("api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunk/{chunkId}/download")
	public List<ControlComponentCodeSharesPayload> downloadGenEncLongCodeShares(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathVariable(Constants.PARAMETER_VALUE_CHUNK_ID)
			final int chunkId) throws IOException {

		return orchestratorClient.downloadGenEncLongCodeShares(electionEventId, verificationCardSetId, chunkId).execute().body();
	}

}
