/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.io.IOException;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationDataPayload;
import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("vv/api/v1/configuration/voterauthenticationdata")
public class VoterAuthenticationDataResource {

	private final VoteVerificationClient voteVerificationClient;
	private final VoteVerificationAdminClient voteVerificationAdminClient;

	public VoterAuthenticationDataResource(
			final VoteVerificationClient voteVerificationClient,
			final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationClient = voteVerificationClient;
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	public void uploadVoterAuthenticationData(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@RequestBody
			final SetupComponentVoterAuthenticationDataPayload setupComponentVoterAuthenticationDataPayload) throws IOException {

		voteVerificationAdminClient.uploadSetupComponentVoterAuthenticationData(electionEventId, verificationCardSetId,
				setupComponentVoterAuthenticationDataPayload).execute();
	}

	@GetMapping("electionevent/{electionEventId}/credentialid/{credentialId}")
	public JsonNode getVoterAuthenticationData(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId) throws IOException {

		validateUUID(electionEventId);
		validateUUID(credentialId);

		return voteVerificationClient.getVoterAuthenticationData(electionEventId, credentialId).execute().body();
	}

}
