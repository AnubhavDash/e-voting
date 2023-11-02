/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;

import ch.post.it.evoting.commandmessaging.Command;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageConsumer;
import ch.post.it.evoting.votingserver.orchestrator.messaging.MessageProducer;
import ch.post.it.evoting.votingserver.orchestrator.messaging.ResponseCompletionCompletableFuture;
import ch.post.it.evoting.votingserver.orchestrator.messaging.ResponseCompletionService;
import ch.post.it.evoting.votingserver.orchestrator.messaging.Serializer;
import ch.post.it.evoting.votingserver.orchestrator.voting.CommandFacade;

@Service
public class KeyGenerationService {

	private final CommandFacade commandFacade;
	private final ResponseCompletionService responseCompletionService;
	private final MessageProducer messageProducer;
	private final Serializer serializer;

	public KeyGenerationService(
			final CommandFacade commandFacade,
			final ResponseCompletionService responseCompletionService,
			final MessageProducer messageProducer,
			final Serializer serializer) {
		this.commandFacade = commandFacade;
		this.responseCompletionService = responseCompletionService;
		this.messageProducer = messageProducer;
		this.serializer = serializer;
	}

	@Transactional
	public String onRequest(final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);
		return messageProducer.sendMessage(controlComponentKeyGenerationRequestPayload);
	}

	public List<ControlComponentPublicKeysPayload> waitForResponse(final String correlationId) {
		checkNotNull(correlationId);

		final ResponseCompletionCompletableFuture<List<ControlComponentPublicKeysPayload>> completableFuture = responseCompletionService.registerForResponseCompletion(
				correlationId, new TypeReference<>() {
				});

		return completableFuture.get();
	}

	@Transactional
	public void onResponse(final String correlationId, final ControlComponentPublicKeysPayload lastReceivedControlComponentPublicKeysPayload) {
		checkNotNull(correlationId);
		checkNotNull(lastReceivedControlComponentPublicKeysPayload);

		final List<Command> allMessagesWithCorrelationId = commandFacade.getAllNodesResponses(correlationId);
		final List<ControlComponentPublicKeysPayload> controlComponentPublicKeysPayloads = allMessagesWithCorrelationId.stream()
				.map(Command::getResponsePayload)
				.map(bytes -> serializer.deserialize(bytes, ControlComponentPublicKeysPayload.class))
				.toList();

		responseCompletionService.notifyResponseCompleted(correlationId, controlComponentPublicKeysPayloads);
	}

	public MessageConsumer.MessageData extractMessageData(final ControlComponentPublicKeysPayload controlComponentPublicKeysPayload) {
		checkNotNull(controlComponentPublicKeysPayload);

		final String contextId = controlComponentPublicKeysPayload.getElectionEventId();
		return new MessageConsumer.MessageData(controlComponentPublicKeysPayload.getElectionEventId(),
				controlComponentPublicKeysPayload.getControlComponentPublicKeys().nodeId(), contextId);
	}

	public ControlComponentPublicKeysPayload deserialize(final byte[] messageBytes) {
		checkNotNull(messageBytes);
		final byte[] messageBytesCopy = Arrays.copyOf(messageBytes, messageBytes.length);

		return serializer.deserialize(messageBytesCopy, ControlComponentPublicKeysPayload.class);
	}
}
