/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.EncryptedLongReturnCodeSharesService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.KeyGenerationService;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationService keyGenerationService;
	private final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService;

	public MessageConsumerConfiguration(
			final KeyGenerationService keyGenerationService,
			final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService) {
		this.keyGenerationService = keyGenerationService;
		this.encryptedLongReturnCodeSharesService = encryptedLongReturnCodeSharesService;
	}

	@Bean
	public List<MessageConsumer.Configuration<?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				genEncLongCodeSharesConfiguration()
		);
	}

	private MessageConsumer.Configuration<ControlComponentPublicKeysPayload> keyGenerationConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentPublicKeysPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				keyGenerationService::extractMessageData,
				keyGenerationService::onResponse,
				keyGenerationService::deserialize,
				true);
	}

	private MessageConsumer.Configuration<ControlComponentCodeSharesPayload> genEncLongCodeSharesConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentCodeSharesPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_ENC_LONG_CODE_SHARES,
				encryptedLongReturnCodeSharesService::extractMessageData,
				encryptedLongReturnCodeSharesService::onResponse,
				encryptedLongReturnCodeSharesService::deserialize,
				false);
	}

}
