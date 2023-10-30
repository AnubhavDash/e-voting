/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.SharedQueue;
import ch.post.it.evoting.votingserver.orchestrator.voting.CommandFacade;

@Component
public class MessageConsumer {

	private static final String QUEUE_NAME = SharedQueue.VOTING_SERVER;
	private static final Logger LOGGER = LoggerFactory.getLogger(MessageConsumer.class);
	private final List<Configuration> configurations;
	private final AggregatorService aggregatorService;
	private final CommandFacade commandFacade;

	public MessageConsumer(final AggregatorService aggregatorService, final List<Configuration> configurations,
			final CommandFacade commandFacade) {
		this.aggregatorService = aggregatorService;
		this.configurations = configurations;
		this.commandFacade = commandFacade;
	}

	@RabbitListener(queues = QUEUE_NAME)
	@Transactional
	public void onMessage(final Message message) {
		checkNotNull(message);
		final String messageType = checkNotNull(message.getMessageProperties().getHeader("message.type"));
		final String correlationId = checkNotNull(message.getMessageProperties().getCorrelationId());

		final Context context;
		final MessageData messageData;
		final Consumer<String> responseHandler;
		final boolean aggregateResults;

		final Class<?> messageClass;
		try {
			messageClass = Class.forName(messageType);
		} catch (final ClassNotFoundException e) {
			throw new IllegalArgumentException("The given message type is unknown.", e);
		}

		final Configuration config = configurations.stream()
				.filter(c -> messageClass.equals(c.messageType))
				.collect(MoreCollectors.onlyElement());

		context = config.context();
		messageData = config.messageDataExtractor.apply(message.getBody());
		responseHandler = config.responseHandler();
		aggregateResults = config.aggregateResults();

		commandFacade.saveResponse(message.getBody(), correlationId, messageData.electionEventId(), context, messageData.nodeId());

		if (aggregateResults) {
			aggregatorService.notifyResponseReceived(correlationId, messageData.contextId(), responseHandler);
		} else {
			LOGGER.info("response received. [contextId: {}, correlationId: {}]", messageData.contextId, correlationId);
			responseHandler.accept(correlationId);
		}
	}

	public record Configuration(
			Class<?> messageType,
			Context context,
			Function<byte[], MessageData> messageDataExtractor,
			Consumer<String> responseHandler,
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


