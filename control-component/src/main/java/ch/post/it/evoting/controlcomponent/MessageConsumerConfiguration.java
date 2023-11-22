/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponent.configuration.electioncontext.ElectionContextProcessor;
import ch.post.it.evoting.controlcomponent.configuration.electioncontext.SetupComponentPublicKeysProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.GenEncLongCodeSharesProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.KeyGenerationProcessor;
import ch.post.it.evoting.controlcomponent.configuration.setupvoting.LongVoteCastReturnCodesAllowListProcessor;
import ch.post.it.evoting.controlcomponent.tally.mixonline.MixDecryptMessagingService;
import ch.post.it.evoting.controlcomponent.voting.confirmvote.LongVoteCastReturnCodesShareHashProcessor;
import ch.post.it.evoting.controlcomponent.voting.confirmvote.LongVoteCastReturnCodesShareVerifyProcessor;
import ch.post.it.evoting.controlcomponent.voting.sendvote.LCCShareProcessor;
import ch.post.it.evoting.controlcomponent.voting.sendvote.PartialDecryptProcessor;
import ch.post.it.evoting.domain.ContextIdExtractor;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.domain.configuration.SetupComponentPublicKeysResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.LongVoteCastReturnCodesAllowListResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.domain.tally.MixDecryptOnlineRequestPayload;
import ch.post.it.evoting.domain.tally.MixDecryptOnlineResponsePayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponenthlVCCPayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponenthlVCCRequestPayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponentlVCCSharePayload;
import ch.post.it.evoting.domain.voting.confirmvote.VotingServerConfirmPayload;
import ch.post.it.evoting.domain.voting.sendvote.CombinedControlComponentPartialDecryptPayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentLCCSharePayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentPartialDecryptPayload;
import ch.post.it.evoting.domain.voting.sendvote.VotingServerEncryptedVotePayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

@Configuration
public class MessageConsumerConfiguration {

	private final LCCShareProcessor lccShareProcessor;
	private final KeyGenerationProcessor keyGenerationProcessor;
	private final PartialDecryptProcessor partialDecryptProcessor;
	private final ElectionContextProcessor electionContextProcessor;
	private final MixDecryptMessagingService mixDecryptMessagingService;
	private final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor;
	private final SetupComponentPublicKeysProcessor setupComponentPublicKeysProcessor;
	private final LongVoteCastReturnCodesAllowListProcessor longVoteCastReturnCodesAllowListProcessor;
	private final LongVoteCastReturnCodesShareHashProcessor longVoteCastReturnCodesShareHashProcessor;
	private final LongVoteCastReturnCodesShareVerifyProcessor longVoteCastReturnCodesShareVerifyProcessor;

	public MessageConsumerConfiguration(
			final LCCShareProcessor lccShareProcessor,
			final KeyGenerationProcessor keyGenerationProcessor,
			final PartialDecryptProcessor partialDecryptProcessor,
			final ElectionContextProcessor electionContextProcessor,
			final MixDecryptMessagingService mixDecryptMessagingService,
			final GenEncLongCodeSharesProcessor genEncLongCodeSharesProcessor,
			final SetupComponentPublicKeysProcessor setupComponentPublicKeysProcessor,
			final LongVoteCastReturnCodesAllowListProcessor longVoteCastReturnCodesAllowListProcessor,
			final LongVoteCastReturnCodesShareHashProcessor longVoteCastReturnCodesShareHashProcessor,
			final LongVoteCastReturnCodesShareVerifyProcessor longVoteCastReturnCodesShareVerifyProcessor) {
		this.lccShareProcessor = lccShareProcessor;
		this.keyGenerationProcessor = keyGenerationProcessor;
		this.partialDecryptProcessor = partialDecryptProcessor;
		this.electionContextProcessor = electionContextProcessor;
		this.mixDecryptMessagingService = mixDecryptMessagingService;
		this.genEncLongCodeSharesProcessor = genEncLongCodeSharesProcessor;
		this.setupComponentPublicKeysProcessor = setupComponentPublicKeysProcessor;
		this.longVoteCastReturnCodesAllowListProcessor = longVoteCastReturnCodesAllowListProcessor;
		this.longVoteCastReturnCodesShareHashProcessor = longVoteCastReturnCodesShareHashProcessor;
		this.longVoteCastReturnCodesShareVerifyProcessor = longVoteCastReturnCodesShareVerifyProcessor;
	}

	@Bean
	public List<MessageConsumer.Configuration<?, ?>> messageConsumerConfigurations() {
		return List.of(
				mixDecOnlineConfiguration(),
				keyGenerationConfiguration(),
				electionEventContextConfiguration(),
				genEncLongCodeSharesConfiguration(),
				setupComponentPublicKeysConfiguration(),
				votingServerEncryptedVoteConfiguration(),
				longVoteCastReturnCodesAllowListConfiguration(),
				combinedControlComponentPartialDecryptConfiguration(),
				votingServerConfirmPayloadConfiguration(),
				controlComponenthlVCCRequestPayloadConfiguration()
		);
	}

	private MessageConsumer.Configuration<ControlComponenthlVCCRequestPayload, ControlComponentlVCCSharePayload> controlComponenthlVCCRequestPayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponenthlVCCRequestPayload.class,
				longVoteCastReturnCodesShareVerifyProcessor::verifyPayloadSignature,
				Context.VOTING_RETURN_CODES_VERIFY_LVCC_SHARE_HASH,
				longVoteCastReturnCodesShareVerifyProcessor::onRequest,
				ContextIdExtractor::extract,
				longVoteCastReturnCodesShareVerifyProcessor::deserializeRequest,
				ControlComponentlVCCSharePayload.class,
				longVoteCastReturnCodesShareVerifyProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<VotingServerConfirmPayload, ControlComponenthlVCCPayload> votingServerConfirmPayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				VotingServerConfirmPayload.class,
				longVoteCastReturnCodesShareHashProcessor::verifyPayloadSignature,
				Context.VOTING_RETURN_CODES_CREATE_LVCC_SHARE_HASH,
				longVoteCastReturnCodesShareHashProcessor::onRequest,
				ContextIdExtractor::extract,
				longVoteCastReturnCodesShareHashProcessor::deserializeRequest,
				ControlComponenthlVCCPayload.class,
				longVoteCastReturnCodesShareHashProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<SetupComponentPublicKeysPayload, SetupComponentPublicKeysResponsePayload> setupComponentPublicKeysConfiguration() {
		return new MessageConsumer.Configuration<>(
				SetupComponentPublicKeysPayload.class,
				setupComponentPublicKeysProcessor::verifyPayloadSignature,
				Context.CONFIGURATION_SETUP_COMPONENT_PUBLIC_KEYS,
				setupComponentPublicKeysProcessor::onRequest,
				ContextIdExtractor::extract,
				setupComponentPublicKeysProcessor::deserializeRequest,
				SetupComponentPublicKeysResponsePayload.class,
				setupComponentPublicKeysProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<CombinedControlComponentPartialDecryptPayload, ControlComponentLCCSharePayload> combinedControlComponentPartialDecryptConfiguration() {
		return new MessageConsumer.Configuration<>(
				CombinedControlComponentPartialDecryptPayload.class,
				lccShareProcessor::verifyPayload,
				Context.VOTING_RETURN_CODES_CREATE_LCC_SHARE,
				lccShareProcessor::generateControlComponentLCCSharePayload,
				ContextIdExtractor::extract,
				lccShareProcessor::deserializeRequest,
				ControlComponentLCCSharePayload.class,
				lccShareProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<VotingServerEncryptedVotePayload, ControlComponentPartialDecryptPayload> votingServerEncryptedVoteConfiguration() {
		return new MessageConsumer.Configuration<>(
				VotingServerEncryptedVotePayload.class,
				partialDecryptProcessor::verifyPayload,
				Context.VOTING_RETURN_CODES_PARTIAL_DECRYPT_PCC,
				partialDecryptProcessor::generatePartiallyDecryptedEncryptedPayload,
				ContextIdExtractor::extract,
				partialDecryptProcessor::deserializeRequest,
				ControlComponentPartialDecryptPayload.class,
				partialDecryptProcessor::serializeResponse);
	}

	private MessageConsumer.Configuration<MixDecryptOnlineRequestPayload, MixDecryptOnlineResponsePayload> mixDecOnlineConfiguration() {
		return new MessageConsumer.Configuration<>(
				MixDecryptOnlineRequestPayload.class,
				mixDecryptMessagingService::verifySignature,
				Context.MIXING_TALLY_MIX_DEC_ONLINE,
				mixDecryptMessagingService::generateMixDecryptOnlineResponsePayload,
				ContextIdExtractor::extract,
				mixDecryptMessagingService::deserializeRequest,
				MixDecryptOnlineResponsePayload.class,
				mixDecryptMessagingService::serializeResponse);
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

	private MessageConsumer.Configuration<SetupComponentLVCCAllowListPayload, LongVoteCastReturnCodesAllowListResponsePayload> longVoteCastReturnCodesAllowListConfiguration() {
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
