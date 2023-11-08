/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageConsumer;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageProducer;
import ch.post.it.evoting.votingserver.orchestrator.messaging.ResponseCompletionService;
import ch.post.it.evoting.votingserver.orchestrator.messaging.Serializer;

@Service
public class ElectionEventContextUploadService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ElectionEventContextUploadService.class);
	private final Serializer serializer;
	private final MessageProducer messageProducer;
	private final ResponseCompletionService responseCompletionService;

	public ElectionEventContextUploadService(
			final Serializer serializer,
			final MessageProducer messageProducer,
			final ResponseCompletionService responseCompletionService) {
		this.serializer = serializer;
		this.messageProducer = messageProducer;
		this.responseCompletionService = responseCompletionService;
	}

	@Transactional
	public String uploadElectionEventContextPayload(final String electionEventId, final ElectionEventContextPayload electionEventContextPayload) {
		validateUUID(electionEventId);
		checkNotNull(electionEventContextPayload);
		checkState(electionEventContextPayload.getElectionEventContext().electionEventId().equals(electionEventId),
				"electionEventId does not match with payload. [electionEventId: %s]", electionEventId);

		final String correlationId = messageProducer.sendMessage(electionEventContextPayload);

		LOGGER.debug("Uploading election event context... [electionEventId: {}, correlationId: {}]", electionEventId, correlationId);

		return correlationId;
	}

	public void waitForResponse(final String correlationId) {
		responseCompletionService.registerForCompletion(correlationId).get();
	}

	public ElectionContextResponsePayload deserializePayload(final byte[] messageBytes) {
		checkNotNull(messageBytes);
		final byte[] messageBytesCopy = Arrays.copyOf(messageBytes, messageBytes.length);

		return serializer.deserialize(messageBytesCopy, ElectionContextResponsePayload.class);
	}

	public MessageConsumer.MessageData extractMessageData(final ElectionContextResponsePayload electionContextResponsePayload) {
		checkNotNull(electionContextResponsePayload);
		return new MessageConsumer.MessageData(electionContextResponsePayload.electionEventId(), electionContextResponsePayload.nodeId(),
				getContextId(electionContextResponsePayload));
	}

	public void onResponse(final String correlationId, final ElectionContextResponsePayload lastReceivedElectionContextResponsePayload) {
		checkNotNull(correlationId);
		checkNotNull(lastReceivedElectionContextResponsePayload);
		final String electionEventId = lastReceivedElectionContextResponsePayload.electionEventId();

		LOGGER.info("Successfully uploaded election event context. [electionEventId: {}, correlationId: {}]",
				electionEventId, correlationId);

		responseCompletionService.notifyCompleted(correlationId);
	}

	private String getContextId(final ElectionContextResponsePayload electionContextResponsePayload) {
		checkNotNull(electionContextResponsePayload);
		return electionContextResponsePayload.electionEventId();
	}
}
