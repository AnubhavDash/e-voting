/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.GenEncLongCodeSharesProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.KeyGenerationProcessor;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationProcessor keyGenerationProcessor;
	private final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor;

	public MessageConsumerConfiguration(
			final KeyGenerationProcessor keyGenerationProcessor,
			final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor) {
		this.keyGenerationProcessor = keyGenerationProcessor;
		this.genEncLongCodeSharesProcessor = genEncLongCodeSharesProcessor;
	}

	@Bean
	public List<MessageConsumer.Configuration<?, ?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				genEncLongCodeSharesConfiguration()
		);
	}

	private MessageConsumer.Configuration<ControlComponentKeyGenerationRequestPayload, ControlComponentPublicKeysPayload> keyGenerationConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentKeyGenerationRequestPayload.class,
				keyGenerationProcessor::validateSignature,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				keyGenerationProcessor::generateKeysPayload,
				keyGenerationProcessor::getContextId,
				keyGenerationProcessor::deserializeRequest,
				ControlComponentPublicKeysPayload.class,
				keyGenerationProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<SetupComponentVerificationDataPayload, ControlComponentCodeSharesPayload> genEncLongCodeSharesConfiguration() {
		return new MessageConsumer.Configuration<>(
				SetupComponentVerificationDataPayload.class,
				genEncLongCodeSharesProcessor::validateSignature,
				Context.CONFIGURATION_RETURN_CODES_GEN_ENC_LONG_CODE_SHARES,
				genEncLongCodeSharesProcessor::genEncLongCodeSharesPayload,
				genEncLongCodeSharesProcessor::getContextId,
				genEncLongCodeSharesProcessor::deserializeRequest,
				ControlComponentCodeSharesPayload.class,
				genEncLongCodeSharesProcessor::serializeResponse);
	}

}
