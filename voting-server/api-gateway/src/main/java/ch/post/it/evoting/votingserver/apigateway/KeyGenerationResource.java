/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import java.io.IOException;
import java.io.UncheckedIOException;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.Context;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("mo")
public class KeyGenerationResource {

	private final OrchestratorClient orchestratorClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	public KeyGenerationResource(final OrchestratorClient orchestratorClient) {
		this.orchestratorClient = orchestratorClient;
	}

	@PostMapping("api/v1/configuration/setupvoting/keygeneration/electionevent/{electionEventId}")
	public JsonNode generateChoiceCodesKeys(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@RequestBody
			final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload,
			@Context
			final HttpServletRequest request) {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);

		try {
			return orchestratorClient.generateCCKeys(electionEventId, controlComponentKeyGenerationRequestPayload, xForwardedFor)
					.execute().body();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

}
