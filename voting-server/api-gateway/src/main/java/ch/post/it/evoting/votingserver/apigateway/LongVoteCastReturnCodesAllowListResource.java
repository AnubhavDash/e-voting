/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.io.IOException;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * API to upload the long vote cast return codes allow list to the control components.
 */
@RestController
@RequestMapping("mo")
public class LongVoteCastReturnCodesAllowListResource {

	private final OrchestratorClient orchestratorClient;

	public LongVoteCastReturnCodesAllowListResource(final OrchestratorClient orchestratorClient) {
		this.orchestratorClient = orchestratorClient;
	}

	/**
	 * Uploads the long vote cast return codes allow list to the message broker orchestrator.
	 *
	 * @param electionEventId       the election event id
	 * @param verificationCardSetId the verification card set id
	 */
	@PostMapping("api/v1/configuration/setupvoting/longvotecastreturncodesallowlist/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	public void uploadLongVoteCastReturnCodesAllowList(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@RequestBody
			final SetupComponentLVCCAllowListPayload setupComponentLVCCAllowListPayload) throws IOException {

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);

		orchestratorClient.uploadLongVoteCastReturnCodesAllowList(electionEventId, verificationCardSetId, setupComponentLVCCAllowListPayload)
				.execute();
	}

}
