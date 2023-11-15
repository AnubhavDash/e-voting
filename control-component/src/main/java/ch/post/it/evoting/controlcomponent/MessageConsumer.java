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
import java.util.Objects;
import java.util.function.Function;

import jakarta.persistence.PersistenceException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.RetryContext;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;

@Component
public class MessageConsumer {

	@VisibleForTesting
	public static final String MESSAGE_TYPE = "message.type";

	private static final Logger LOGGER = LoggerFactory.getLogger(MessageConsumer.class);

	private final List<Configuration<?, ?>> configurations;
	private final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor;
	private final RabbitTemplate rabbitTemplate;

	@Value("${nodeID}")
	private int nodeId;

	MessageConsumer(
			final List<Configuration<?, ?>> configurations,
			final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor,
			final RabbitTemplate rabbitTemplate) {
		this.configurations = configurations;
		this.exactlyOnceCommandExecutor = exactlyOnceCommandExecutor;
		this.rabbitTemplate = rabbitTemplate;
	}

	@SuppressWarnings("java:S2139") // Disable this rule to ensure, on purpose, that the exception is logged.
	@Retryable(retryFor = PersistenceException.class, maxAttempts = 2, backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000, random = true))
	@RabbitListener(queues = CONTROL_COMPONENT + "${nodeID}", autoStartup = "false", concurrency = "4")
	@Transactional
	public <T, U> void onMessage(final Message message) {
		try {
			checkNotNull(message);
			final MessageProperties messageProperties = checkNotNull(message.getMessageProperties());
			final String requestMessageType = checkNotNull(messageProperties.getHeader(MESSAGE_TYPE));
			final String correlationId = checkNotNull(messageProperties.getCorrelationId());

			LOGGER.info("Received new request. [requestMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType, correlationId, nodeId);

			final byte[] messageBody = message.getBody();

			@SuppressWarnings("unchecked")
			final Configuration<T, U> configuration = (Configuration<T, U>) getConfiguration(requestMessageType);

			final T payload = configuration.requestDeserializer().apply(messageBody);

			checkState(configuration.signatureValidator().apply(payload),
					"The signature is not valid. [requestMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType, correlationId, nodeId);

			final String contextId = configuration.contextIdExtractor().apply(payload);
			final Context context = configuration.context();
			final Function<T, U> exactlyOnceTask = configuration.exactlyOnceTask();
			final Function<U, byte[]> responseSerializer = configuration.responseSerializer();

			retryLogging(contextId, correlationId, payload);

			// Exactly once process the payload.
			final ExactlyOnceCommand<U> exactlyOnceCommand = new ExactlyOnceCommand.Builder<U>()
					.setCorrelationId(correlationId)
					.setContextId(contextId)
					.setContext(context.toString())
					.setTask(() -> exactlyOnceTask.apply(payload))
					.setSerializer(responseSerializer)
					.setRequestContent(messageBody)
					.build();

			final byte[] responseAsBytes = exactlyOnceCommandExecutor.process(exactlyOnceCommand);

			final Message responseMessage = Messages.createMessage(correlationId, responseAsBytes);
			final String responseMessageTypeName = configuration.responseType.getName();
			responseMessage.getMessageProperties().setHeader(MESSAGE_TYPE, responseMessageTypeName);

			rabbitTemplate.send(RABBITMQ_EXCHANGE, VOTING_SERVER, responseMessage);

			LOGGER.info("Response sent. [requestMessageType: {}, responseMessageType: {}, correlationId: {}, nodeId: {}]", requestMessageType,
					responseMessageTypeName, correlationId, nodeId);
		} catch (final Exception e) {
			LOGGER.error("Unable to consume message.", e);
			throw e;
		}
	}

	private <T> void retryLogging(final String contextId, final String correlationId, final T payload) {
		final RetryContext retryContext = RetrySynchronizationManager.getContext();
		final String payloadName = payload.getClass().getName();
		checkState(Objects.nonNull(retryContext), "The retry context cannot be null. [contextId: {}, nodeId: {}, correlationId: {}, payloadName: {}]",
				contextId, nodeId, correlationId, payloadName);

		final int retryNumber = retryContext.getRetryCount();
		if (retryNumber != 0) {
			LOGGER.warn(
					"Above SQL Error 23505 is expected. Retrying operation. [retryNumber: {}, contextId: {}, nodeId: {}, correlationId: {}, payloadName: {}]",
					retryNumber, contextId, nodeId, correlationId, payloadName);
		}
	}

	private Configuration<?, ?> getConfiguration(final String requestMessageType) {
		final Class<?> messageClass;
		try {
			messageClass = Class.forName(requestMessageType);
		} catch (final ClassNotFoundException e) {
			throw new IllegalArgumentException(
					String.format("The given request message type is unknown. [requestMessageType: %s]", requestMessageType), e);
		}

		return configurations.stream()
				.filter(c -> messageClass.equals(c.requestType()))
				.collect(MoreCollectors.onlyElement());
	}

	public record Configuration<T, U>(
			Class<T> requestType,
			Function<T, Boolean> signatureValidator,
			Context context,
			Function<T, U> exactlyOnceTask,
			Function<T, String> contextIdExtractor,
			Function<byte[], T> requestDeserializer,
			Class<U> responseType,
			Function<U, byte[]> responseSerializer) {
	}

}


