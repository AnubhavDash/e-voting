/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static ch.post.it.evoting.domain.SharedQueue.CONTROL_COMPONENT;
import static ch.post.it.evoting.domain.SharedQueue.VOTING_SERVER;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.votingserver.ArtemisSupport;
import ch.post.it.evoting.votingserver.BroadcastIntegrationTestService;

@DisplayName("ElectionEventContextService integration test")
class ElectionEventContextUploadServiceIT extends ArtemisSupport {

	@Autowired
	private ElectionEventContextUploadService electionEventContextUploadService;

	@Autowired
	private BroadcastIntegrationTestService broadcastIntegrationTestService;

	@Autowired
	private ObjectMapper objectMapper;

	private final String electionEventId = "B6B99AE493295AE7C378436C0B5F7E62";

	@Test
	@DisplayName("Process ElectionEventContextPayload")
	void firstTimeCommand() throws IOException, InterruptedException {

		final Context context = Context.CONFIGURATION_ELECTION_CONTEXT;

		final CountDownLatch serviceCountDownLatch = new CountDownLatch(1);

		final Resource payloadsResource = new ClassPathResource("/orchestrator/configuration/electioncontext/election-event-context-payload.json");

		final ElectionEventContextPayload requestPayload = objectMapper.readValue(payloadsResource.getFile(), ElectionEventContextPayload.class);

		final ExecutorService executorService = Executors.newFixedThreadPool(1, new CustomizableThreadFactory("service-pool-"));

		// Call the service in a separate thread and wait for the results.
		executorService.execute(() -> {
			final String correlationId = electionEventContextUploadService.uploadElectionEventContextPayload(electionEventId, requestPayload);
			electionEventContextUploadService.waitForResponse(correlationId);
			serviceCountDownLatch.countDown();
		});

		broadcastIntegrationTestService.awaitBroadcastRequestsSaved(context, electionEventId, 30, SECONDS);

		final Resource ccPayloadsResource = new ClassPathResource(
				"/orchestrator/configuration/electioncontext/election-context-response-payloads.json");
		final List<ElectionContextResponsePayload> responsePayloads = objectMapper.readValue(ccPayloadsResource.getFile(),
				new TypeReference<>() {
				});

		broadcastIntegrationTestService.respondWith(CONTROL_COMPONENT, VOTING_SERVER, nodeId -> responsePayloads.get(nodeId - 1));

		assertTrue(serviceCountDownLatch.await(30, SECONDS));
	}
}
