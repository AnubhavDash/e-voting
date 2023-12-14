/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.domain.SharedQueue.MESSAGE_HEADER_MESSAGE_TYPE;
import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.votingserver.orchestrator.voting.CommandFacade;

@Service
public class MessageProducer {

	private final Serializer serializer;
	private final JmsTemplate jmsTemplate;
	private final CommandFacade commandFacade;
	private final List<Configuration<?>> configurations;

	public MessageProducer(
			final JmsTemplate jmsTemplate,
			final Serializer serializer,
			final CommandFacade commandFacade,
			final List<Configuration<?>> configurations) {
		this.serializer = serializer;
		this.jmsTemplate = jmsTemplate;
		this.commandFacade = commandFacade;
		this.configurations = configurations;
	}

	public String generateCorrelationId() {
		return UUID.randomUUID().toString();
	}

	@Transactional
	public <T> String sendMessage(final T msg, final String correlationId) {
		checkNotNull(correlationId);
		return sendMessage(msg, correlationId, NODE_IDS);
	}

	@Transactional
	public <T> String sendMessage(final T msg) {
		return sendMessage(msg, generateCorrelationId(), NODE_IDS);
	}

	@Transactional
	public <T> String sendMessage(final T msg, final Integer nodeId) {
		return sendMessage(msg, generateCorrelationId(), Set.of(nodeId));
	}

	@Transactional
	public <T> String sendMessage(final T msg, final String correlationId, final Integer nodeId) {
		return sendMessage(msg, correlationId, Set.of(nodeId));
	}

	@SuppressWarnings("unchecked")
	protected <T> String sendMessage(final T msg, final String correlationId, final Set<Integer> nodes) {
		checkNotNull(msg);
		checkNotNull(nodes);

		final Configuration<T> configuration = (Configuration<T>) configurations.stream()
				.filter(config -> config.messageType().equals(msg.getClass()))
				.collect(MoreCollectors.onlyElement());

		if (configuration.broadcast()) {
			checkState(nodes.containsAll(NODE_IDS) && nodes.size() == NODE_IDS.size());
		} else {
			checkState(nodes.size() == 1);
		}

		final String contextId = configuration.contextIdGenerator().apply(msg);
		final Context context = configuration.context();
		final String queuePattern = configuration.queuePattern();

		final byte[] payload = serializer.serialize(msg);

		nodes.forEach(nodeId -> commandFacade.saveRequest(payload, correlationId, contextId, context, nodeId));

		nodes.forEach(nodeId ->
				jmsTemplate.convertAndSend(queuePattern + nodeId, payload, jmsMessage -> {
					jmsMessage.setJMSCorrelationID(correlationId);
					jmsMessage.setStringProperty(MESSAGE_HEADER_MESSAGE_TYPE, msg.getClass().getName());
					return jmsMessage;
				})
		);

		return correlationId;
	}

	public record Configuration<T>(Class<T> messageType, Context context, Function<T, String> contextIdGenerator, String queuePattern,
								   boolean broadcast) {
		public Configuration {
			checkNotNull(messageType);
			checkNotNull(context);
			checkNotNull(contextIdGenerator);
			checkNotNull(queuePattern);
		}
	}
}
