/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;

@RestController
@RequestMapping("/api/v1/configuration/setupvoting")
public class KeyGenerationController {

	private static final Logger LOGGER = LoggerFactory.getLogger(KeyGenerationController.class);
	private final KeyGenerationService keyGenerationService;

	public KeyGenerationController(final KeyGenerationService keyGenerationService) {
		this.keyGenerationService = keyGenerationService;
	}

	@PostMapping("/keygeneration/electionevent/{electionEventId}")
	public List<ControlComponentPublicKeysPayload> getKeyGenerations(
			@PathVariable
			final String electionEventId,
			@RequestBody
			final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {

		validateUUID(electionEventId);
		checkNotNull(controlComponentKeyGenerationRequestPayload);

		LOGGER.info("Processing Key Generation calculation. [contextId: {}]", electionEventId);

		final String correlationId = keyGenerationService.onRequest(controlComponentKeyGenerationRequestPayload);
		return keyGenerationService.waitForResponse(correlationId);
	}
}
