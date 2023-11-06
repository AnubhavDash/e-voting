/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.ElectionEventContextService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.EncryptedLongReturnCodeSharesService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.KeyGenerationService;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationService keyGenerationService;
	private final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService;

	private final ElectionEventContextService electionEventContextService;

	public MessageConsumerConfiguration(
			final KeyGenerationService keyGenerationService,
			final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService,
			final ElectionEventContextService electionEventContextService) {
		this.keyGenerationService = keyGenerationService;
		this.encryptedLongReturnCodeSharesService = encryptedLongReturnCodeSharesService;
		this.electionEventContextService = electionEventContextService;
	}

	@Bean
	public List<MessageConsumer.Configuration<?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				genEncLongCodeSharesConfiguration(),
				electionEventContextPayloadConfiguration()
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

	private MessageConsumer.Configuration<ElectionContextResponsePayload> electionEventContextPayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ElectionContextResponsePayload.class,
				Context.CONFIGURATION_ELECTION_CONTEXT,
				electionEventContextService::extractMessageData,
				electionEventContextService::onResponse,
				electionEventContextService::deserializePayload,
				true);
	}

}
