/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponent.configuration.electioncontext.ElectionContextProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.GenEncLongCodeSharesProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.KeyGenerationProcessor;
import ch.post.it.evoting.domain.ContextIdExtractor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.LongVoteCastReturnCodesAllowListProcessor;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.LongVoteCastReturnCodesAllowListResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationProcessor keyGenerationProcessor;
	private final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor;
	private final ElectionContextProcessor electionContextProcessor;

	private final LongVoteCastReturnCodesAllowListProcessor longVoteCastReturnCodesAllowListProcessor;

	public MessageConsumerConfiguration(
			final KeyGenerationProcessor keyGenerationProcessor,
			final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor,
			final ElectionContextProcessor electionContextProcessor,
			LongVoteCastReturnCodesAllowListProcessor longVoteCastReturnCodesAllowListProcessor) {
		this.keyGenerationProcessor = keyGenerationProcessor;
		this.genEncLongCodeSharesProcessor = genEncLongCodeSharesProcessor;
		this.electionContextProcessor = electionContextProcessor;
		this.longVoteCastReturnCodesAllowListProcessor = longVoteCastReturnCodesAllowListProcessor;
	}

	@Bean
	public List<MessageConsumer.Configuration<?, ?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				genEncLongCodeSharesConfiguration(),
				electionEventContextConfiguration(),
				longVoteCastReturnCodesAllowList()
		);
	}

	private MessageConsumer.Configuration<ControlComponentKeyGenerationRequestPayload, ControlComponentPublicKeysPayload> keyGenerationConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentKeyGenerationRequestPayload.class,
				keyGenerationProcessor::validateSignature,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				keyGenerationProcessor::generateKeysPayload,
				ContextIdExtractor::extract,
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
				ContextIdExtractor::extract,
				genEncLongCodeSharesProcessor::deserializeRequest,
				ControlComponentCodeSharesPayload.class,
				genEncLongCodeSharesProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<ElectionEventContextPayload, ElectionContextResponsePayload> electionEventContextConfiguration() {
		return new MessageConsumer.Configuration<>(
				ElectionEventContextPayload.class,
				electionContextProcessor::verifyPayloadSignature,
				Context.CONFIGURATION_ELECTION_CONTEXT,
				electionContextProcessor::onRequest,
				ContextIdExtractor::extract,
				electionContextProcessor::deserializeRequest,
				ElectionContextResponsePayload.class,
				electionContextProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<SetupComponentLVCCAllowListPayload, LongVoteCastReturnCodesAllowListResponsePayload> longVoteCastReturnCodesAllowList() {
		return new MessageConsumer.Configuration<>(
				SetupComponentLVCCAllowListPayload.class,
				longVoteCastReturnCodesAllowListProcessor::verifyPayloadSignature,
				Context.CONFIGURATION_SETUP_VOTING_LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST,
				longVoteCastReturnCodesAllowListProcessor::onRequest,
				longVoteCastReturnCodesAllowListProcessor::getContextId,
				longVoteCastReturnCodesAllowListProcessor::deserializeRequest,
				LongVoteCastReturnCodesAllowListResponsePayload.class,
				longVoteCastReturnCodesAllowListProcessor::serializeResponse);
	}

}
