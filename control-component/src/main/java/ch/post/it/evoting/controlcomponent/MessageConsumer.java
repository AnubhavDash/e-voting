/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import static ch.post.it.evoting.controlcomponent.ControlComponentsApplicationBootstrap.RABBITMQ_EXCHANGE;
import static ch.post.it.evoting.domain.SharedQueue.CONTROL_COMPONENT;
import static ch.post.it.evoting.domain.SharedQueue.VOTING_SERVER;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.List;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;

@Component
public class MessageConsumer {
	private static final Logger LOGGER = LoggerFactory.getLogger(MessageConsumer.class);
	private static final String MESSAGE_TYPE = "message.type";

	private final List<Configuration<?>> configurations;
	private final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor;
	private final RabbitTemplate rabbitTemplate;

	@Value("${nodeID}")
	private int nodeId;

	MessageConsumer(
			final List<Configuration<?>> configurations,
			final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor,
			final RabbitTemplate rabbitTemplate) {
		this.configurations = configurations;
		this.exactlyOnceCommandExecutor = exactlyOnceCommandExecutor;
		this.rabbitTemplate = rabbitTemplate;
	}

	@RabbitListener(queues = CONTROL_COMPONENT + "${nodeID}", autoStartup = "false", errorHandler = "exceptionsHandler")
	@Transactional
	public <T> void onMessage(final Message message) {
		checkNotNull(message);
		final MessageProperties messageProperties = checkNotNull(message.getMessageProperties());
		final String requestMessageType = checkNotNull(messageProperties.getHeader(MESSAGE_TYPE));
		final String correlationId = checkNotNull(messageProperties.getCorrelationId());

		LOGGER.info("Received new request. [requestMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType, correlationId, nodeId);

		final byte[] messageBody = message.getBody();

		@SuppressWarnings("unchecked")
		final Configuration<T> configuration = (Configuration<T>) getConfiguration(requestMessageType);

		final T payload = configuration.deserializer.apply(messageBody);

		checkState(configuration.signatureValidator.apply(payload),
				"The signature is not valid. [requestMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType, correlationId, nodeId);

		final String contextId = configuration.contextIdExtractor.apply(payload);
		final Context context = configuration.context;
		final Function<T, byte[]> exactlyOnceTask = configuration.exactlyOnceTask();

		// Process key generation payload.
		final ExactlyOnceCommand exactlyOnceCommand = new ExactlyOnceCommand.Builder()
				.setCorrelationId(correlationId)
				.setContextId(contextId)
				.setContext(context.toString())
				.setTask(() -> exactlyOnceTask.apply(payload))
				.setRequestContent(messageBody)
				.build();

		final byte[] responsePayloadBytes = exactlyOnceCommandExecutor.process(exactlyOnceCommand);

		final Message responseMessage = Messages.createMessage(correlationId, responsePayloadBytes);
		final String responseMessageTypeName = configuration.responseType.getName();
		responseMessage.getMessageProperties().setHeader(MESSAGE_TYPE, responseMessageTypeName);

		rabbitTemplate.send(RABBITMQ_EXCHANGE, VOTING_SERVER, responseMessage);

		LOGGER.info("Response sent. [requestMessageType: {}, responseMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType,
				responseMessageTypeName, correlationId, nodeId);
	}

	private Configuration<?> getConfiguration(final String requestMessageType) {
		final Class<?> messageClass;
		try {
			messageClass = Class.forName(requestMessageType);
		} catch (final ClassNotFoundException e) {
			throw new IllegalArgumentException(
					String.format("The given request message type is unknown. [requestMessageType: %s]", requestMessageType), e);
		}

		return configurations.stream()
				.filter(c -> messageClass.equals(c.requestType))
				.collect(MoreCollectors.onlyElement());
	}

	public record Configuration<T>(
			Class<T> requestType,
			Function<T, Boolean> signatureValidator,
			Context context,
			Function<T, byte[]> exactlyOnceTask,
			Function<T, String> contextIdExtractor,
			Function<byte[], T> deserializer,
			Class<?> responseType) {
	}

}


