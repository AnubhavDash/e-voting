/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.KeyGenerationProcessor;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.election.ControlComponentPublicKeys;

@Configuration
public class MessageConsumerConfig {

	private final KeyGenerationProcessor keyGenerationProcessor;

	public MessageConsumerConfig(final KeyGenerationProcessor keyGenerationProcessor) {
		this.keyGenerationProcessor = keyGenerationProcessor;
	}

	@Bean
	public List<MessageConsumer.Configuration<?>> consumerConfigs() {
		return List.of(
				keyGenerationConfiguration()
		);
	}

	private MessageConsumer.Configuration<ControlComponentKeyGenerationRequestPayload> keyGenerationConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentKeyGenerationRequestPayload.class,
				keyGenerationProcessor::validateSignature,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				keyGenerationProcessor::generateKeysPayload,
				keyGenerationProcessor::getContextId,
				keyGenerationProcessor::deserialize,
				ControlComponentPublicKeys.class);
	}

}
