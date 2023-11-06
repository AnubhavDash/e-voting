/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageConsumer;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageProducer;

@Service
public class ElectionEventContextService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ElectionEventContextService.class);

	private final ObjectMapper objectMapper;

	private final MessageProducer messageProducer;

	public ElectionEventContextService(
			final ObjectMapper objectMapper,
			final MessageProducer messageProducer) {
		this.objectMapper = objectMapper;
		this.messageProducer = messageProducer;
	}

	public void uploadElectionEventContextPayload(final String electionEventId, final ElectionEventContextPayload electionEventContextPayload) {
		validateUUID(electionEventId);
		checkNotNull(electionEventContextPayload);
		checkState(electionEventContextPayload.getElectionEventContext().electionEventId().equals(electionEventId),
				"electionEventId does not match with payload. [electionEventId: %s]", electionEventId);

		final String correlationId = messageProducer.sendMessage(electionEventContextPayload);

		LOGGER.debug("Uploading election event context... [electionEventId: {}, correlationId: {}]", electionEventId, correlationId);

	}

	public ElectionContextResponsePayload deserializePayload(final byte[] payload) {
		try {
			return objectMapper.readValue(payload, ElectionContextResponsePayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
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
	}

	private String getContextId(final ElectionContextResponsePayload electionContextResponsePayload) {
		checkNotNull(electionContextResponsePayload);
		return electionContextResponsePayload.electionEventId();
	}
}
