/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.domain.SharedQueue.GEN_KEYS_CCR_REQUEST_PATTERN;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;

@Configuration
public class MessageProducerConfig {
	@Bean
	public List<MessageProducer.Configuration<?>> producerConfigs() {
		return List.of(
				controlComponentKeyGenerationRequestPayloadConfiguration()
		);
	}

	private MessageProducer.Configuration<ControlComponentKeyGenerationRequestPayload> controlComponentKeyGenerationRequestPayloadConfiguration() {
		return new MessageProducer.Configuration<>(ControlComponentKeyGenerationRequestPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR, ControlComponentKeyGenerationRequestPayload::electionEventId,
				GEN_KEYS_CCR_REQUEST_PATTERN, true);
	}
}
