/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.SharedQueue;
import ch.post.it.evoting.votingserver.orchestrator.voting.CommandFacade;

@Component
public class MessageConsumer {

	@VisibleForTesting
	public static final String MESSAGE_TYPE = "message.type";

	private static final Logger LOGGER = LoggerFactory.getLogger(MessageConsumer.class);
	private static final String QUEUE_NAME = SharedQueue.VOTING_SERVER;

	private final List<Configuration<?>> configurations;
	private final AggregatorService aggregatorService;
	private final CommandFacade commandFacade;

	public MessageConsumer(
			final AggregatorService aggregatorService,
			final List<Configuration<?>> configurations,
			final CommandFacade commandFacade) {
		this.aggregatorService = aggregatorService;
		this.configurations = configurations;
		this.commandFacade = commandFacade;
	}

	@SuppressWarnings("java:S2139") // Disable this rule to ensure, on purpose, that the exception is logged.
	@RabbitListener(queues = QUEUE_NAME)
	@Transactional
	public <T> void onMessage(final Message message) {
		try {
			checkNotNull(message);
			final MessageProperties messageProperties = checkNotNull(message.getMessageProperties());
			final String messageType = checkNotNull(messageProperties.getHeader(MESSAGE_TYPE));
			final String correlationId = checkNotNull(messageProperties.getCorrelationId());

			final byte[] messageBody = message.getBody();

			@SuppressWarnings("unchecked")
			final Configuration<T> configuration = (Configuration<T>) getConfiguration(messageType);

			final Context context = configuration.context();
			final T payload = configuration.deserializer().apply(messageBody);
			final MessageData messageData = configuration.messageDataExtractor().apply(payload);
			final BiConsumer<String, T> responseHandler = configuration.responseHandler();
			final boolean aggregateResults = configuration.aggregateResults();
			final String contextId = messageData.contextId();

			commandFacade.saveResponse(messageBody, correlationId, contextId, context, messageData.nodeId());

			if (aggregateResults) {
				aggregatorService.notifyResponseReceived(correlationId, contextId, payload, responseHandler);
			} else {
				LOGGER.info("response received. [contextId: {}, correlationId: {}]", contextId, correlationId);
				responseHandler.accept(correlationId, payload);
			}
		}
		catch (final Exception e) {
			LOGGER.error("Unable to consume message.", e);
			throw e;
		}
	}

	private Configuration<?> getConfiguration(final String messageType) {
		final Class<?> messageClass;
		try {
			messageClass = Class.forName(messageType);
		} catch (final ClassNotFoundException e) {
			throw new IllegalArgumentException(String.format("The given request message type is unknown. [messageType: %s]", messageType), e);
		}

		return configurations.stream()
				.filter(c -> messageClass.equals(c.messageType()))
				.collect(MoreCollectors.onlyElement());
	}

	public record Configuration<T>(
			Class<T> messageType,
			Context context,
			Function<T, MessageData> messageDataExtractor,
			BiConsumer<String, T> responseHandler,
			Function<byte[], T> deserializer,
			boolean aggregateResults) {
	}

	public record MessageData(String electionEventId, Integer nodeId, String contextId) {
		public MessageData {
			validateUUID(electionEventId);
			checkNotNull(nodeId);
			checkState(NODE_IDS.contains(nodeId), "The nodeId does not correspond to a valid one. [nodeId: %s].", nodeId);
			checkNotNull(contextId);
		}
	}
}


