/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("/api/ov/voting/{version}/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/credentialId/{credentialId}/verificationcard/{verificationCardId}")
public class ConfirmationResource {

	private final WebClient voteVerificationWebClient;

	ConfirmationResource(final WebClient voteVerificationWebClient) {
		this.voteVerificationWebClient = voteVerificationWebClient;
	}

	@PostMapping("/confirm")
	public JsonNode confirm(
			@PathVariable(Constants.PARAMETER_VALUE_VERSION)
			final String version,
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathVariable(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_ID)
			final String verificationCardId,
			@RequestBody
			final String confirmationKeyJson) {

		final String url = String.format(
				"castcodes/electionevent/%s/verificationcardset/%s/credentialId/%s/verificationcard/%s",
				electionEventId, verificationCardSetId, credentialId, verificationCardId);

		return voteVerificationWebClient
				.post()
				.uri(url)
				.bodyValue(confirmationKeyJson)
				.retrieve()
				.bodyToMono(JsonNode.class)
				.block();
	}

}
