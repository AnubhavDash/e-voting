/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.evotinglibraries.domain.election.ControlComponentPublicKeys;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.KeyGenerationService;

@Configuration
public class MessageConsumerConfig {

	private final KeyGenerationService keyGenerationService;

	public MessageConsumerConfig(final KeyGenerationService keyGenerationService) {
		this.keyGenerationService = keyGenerationService;
	}

	@Bean
	public List<MessageConsumer.Configuration> consumerConfigs() {
		return List.of(
				keyGenerationConfiguration()
		);
	}

	private MessageConsumer.Configuration keyGenerationConfiguration() {
		return new MessageConsumer.Configuration(ControlComponentPublicKeys.class, Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				keyGenerationService::extractMessageData, keyGenerationService::onResponse, true);
	}

}
