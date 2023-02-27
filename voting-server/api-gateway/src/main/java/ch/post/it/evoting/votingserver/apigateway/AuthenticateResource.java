/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.io.IOException;
import java.io.UncheckedIOException;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.Context;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("api/ov/voting/{version}/electionevent/{electionEventId}/credentialId/{credentialId}")
public class AuthenticateResource {

	private final VoteVerificationClient voteVerificationClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	AuthenticateResource(final VoteVerificationClient voteVerificationClient) {
		this.voteVerificationClient = voteVerificationClient;
	}

	@GetMapping("authenticate")
	public JsonNode authenticate(
			@PathVariable(Constants.PARAMETER_VALUE_VERSION)
			final String version,
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId,
			@Context
			final HttpServletRequest request) {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);

		validateUUID(electionEventId);
		validateUUID(credentialId);

		final JsonNode processResponse;
		try {
			processResponse = voteVerificationClient.authenticate(electionEventId, credentialId, xForwardedFor).execute().body();
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to communicate with the voteverification.", e);
		}

		return processResponse;
	}

}
