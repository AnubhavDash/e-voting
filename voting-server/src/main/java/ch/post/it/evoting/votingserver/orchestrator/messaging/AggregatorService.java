/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.benmanes.caffeine.cache.Cache;

import ch.post.it.evoting.commandmessaging.CommandService;

@Service
public class AggregatorService {

	static final String AGGREGATOR_TOPIC_EXCHANGE = "aggregator-topic-exchange";
	static final String ROUTING_KEY = "aggregator";

	private static final Logger LOGGER = LoggerFactory.getLogger(AggregatorService.class);

	private final Cache<String, CompletableFuture<String>> inFlightRequests;
	private final BroadcastAggregatorProducer broadcastAggregatorProducer;
	private final CommandService commandService;
	private final ApplicationEventPublisher applicationEventPublisher;

	public AggregatorService(
			final Cache<String, CompletableFuture<String>> inFlightRequests,
			final BroadcastAggregatorProducer broadcastAggregatorProducer,
			final CommandService commandService,
			final ApplicationEventPublisher applicationEventPublisher) {
		this.inFlightRequests = inFlightRequests;
		this.broadcastAggregatorProducer = broadcastAggregatorProducer;
		this.commandService = commandService;
		this.applicationEventPublisher = applicationEventPublisher;
	}

	/**
	 * Notifies that a partial response has been received. In the case the expected number of responses are received, this will trigger the consumer
	 * to handle the response.
	 *
	 * @param correlationId   the correlation id. Must be non-null.
	 * @param contextId       the context id. Must be non-null.
	 * @param payload         the payload. Must be non-null.
	 * @param responseHandler the response handler. A consumer handling the business to be executed once all messages are received. Must be non-null.
	 */
	@Transactional
	public <T> void notifyResponseReceived(final String correlationId, final String contextId, final T payload,
			final BiConsumer<String, T> responseHandler) {
		checkNotNull(correlationId);
		checkNotNull(contextId);
		checkNotNull(payload);
		checkNotNull(responseHandler);
		final int count = commandService.countAllCommandsWithResponsePayload(correlationId);
		if (count == NODE_IDS.size()) {
			LOGGER.info("All nodes have returned their contributions. [contextId: {}, correlationId: {}]", contextId, correlationId);
			responseHandler.accept(correlationId, payload);
		} else {
			LOGGER.info("Not all nodes have returned their contributions. [contextId: {}, correlationId: {}, count: {}]", contextId, correlationId,
					count);
		}
	}

	@Deprecated(forRemoval = true)
	@Transactional
	public void notifyPartialResponseReceived(final String correlationId, final String contextId) {
		if (commandService.countAllCommandsWithResponsePayload(correlationId) == NODE_IDS.size()) {
			LOGGER.info("All nodes have returned their contributions. [contextId: {}, correlationId: {}]", contextId, correlationId);
			applicationEventPublisher.publishEvent(new LocalAggregatorApplicationEvent(this, correlationId));
		}
	}

	@Deprecated(forRemoval = true)
	public void notifyExceptionOccurred(final String correlationId) {
		final CompletableFuture<String> requestsIfPresent = inFlightRequests.getIfPresent(correlationId);
		if (requestsIfPresent != null) {
			requestsIfPresent.cancel(true);
		}
	}

	@Deprecated(forRemoval = true)
	@EventListener
	public void processLocalAggregatorEvent(final LocalAggregatorApplicationEvent localAggregatorApplicationEvent) {
		final String correlationId = localAggregatorApplicationEvent.getCorrelationId();

		final CompletableFuture<String> requestsIfPresent = inFlightRequests.getIfPresent(correlationId);
		if (requestsIfPresent != null) {
			notifyController(correlationId, requestsIfPresent);
		} else {
			broadcastAggregatorProducer.broadcastAggregatorMessage(correlationId);
			LOGGER.info("Found no entry for correlationId locally. Sent aggregator event to aggregator topic. [correlationId: {}]", correlationId);
		}
	}

	@Deprecated(forRemoval = true)
	void processBroadcastAggregatorMessage(final BroadcastAggregatorMessage broadcastAggregatorMessage) {
		final String correlationId = broadcastAggregatorMessage.correlationId();

		final CompletableFuture<String> requestsIfPresent = inFlightRequests.getIfPresent(correlationId);
		if (requestsIfPresent != null) {
			notifyController(correlationId, requestsIfPresent);
		} else {
			LOGGER.debug(
					"Found no entry for aggregator message corresponding to correlationId locally, no further action required. [correlationId: {}]",
					correlationId);
		}
	}

	@Deprecated(forRemoval = true)
	private void notifyController(String correlationId, CompletableFuture<String> completableFuture) {
		completableFuture.complete(correlationId);
		LOGGER.info("Found entry for correlationId locally. CompletableFuture completed, controller can now return the response. [correlationId: {}]",
				correlationId);
	}
}
