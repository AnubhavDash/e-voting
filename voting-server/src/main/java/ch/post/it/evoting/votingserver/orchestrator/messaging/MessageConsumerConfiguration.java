/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.domain.configuration.SetupComponentPublicKeysResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.LongVoteCastReturnCodesAllowListResponsePayload;
import ch.post.it.evoting.domain.tally.MixDecryptOnlineResponsePayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponenthlVCCPayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponentlVCCSharePayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentLCCSharePayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentPartialDecryptPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.ElectionEventContextUploadService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.EncryptedLongReturnCodeSharesService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.KeyGenerationService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.LongVoteCastReturnCodesAllowListService;
import ch.post.it.evoting.votingserver.orchestrator.tally.MixDecryptOnlineService;
import ch.post.it.evoting.votingserver.processor.SetupComponentPublicKeysService;
import ch.post.it.evoting.votingserver.processor.voting.confirmvote.VoteCastReturnCodeService;
import ch.post.it.evoting.votingserver.processor.voting.sendvote.ChoiceReturnCodesService;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationService keyGenerationService;
	private final MixDecryptOnlineService mixDecryptOnlineService;
	private final ChoiceReturnCodesService choiceReturnCodesService;
	private final SetupComponentPublicKeysService setupComponentPublicKeysService;
	private final ElectionEventContextUploadService electionEventContextUploadService;
	private final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService;
	private final LongVoteCastReturnCodesAllowListService longVoteCastReturnCodesAllowListService;
	private final VoteCastReturnCodeService voteCastReturnCodeService;

	public MessageConsumerConfiguration(
			final KeyGenerationService keyGenerationService,
			final MixDecryptOnlineService mixDecryptOnlineService,
			final ChoiceReturnCodesService choiceReturnCodesService,
			final SetupComponentPublicKeysService setupComponentPublicKeysService,
			final ElectionEventContextUploadService electionEventContextUploadService,
			final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService,
			final LongVoteCastReturnCodesAllowListService longVoteCastReturnCodesAllowListService,
			final VoteCastReturnCodeService voteCastReturnCodeService) {
		this.keyGenerationService = keyGenerationService;
		this.mixDecryptOnlineService = mixDecryptOnlineService;
		this.choiceReturnCodesService = choiceReturnCodesService;
		this.setupComponentPublicKeysService = setupComponentPublicKeysService;
		this.electionEventContextUploadService = electionEventContextUploadService;
		this.encryptedLongReturnCodeSharesService = encryptedLongReturnCodeSharesService;
		this.longVoteCastReturnCodesAllowListService = longVoteCastReturnCodesAllowListService;
		this.voteCastReturnCodeService = voteCastReturnCodeService;
	}

	@Bean
	public List<MessageConsumer.Configuration<?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				controlComponentMixDecOnline(),
				genEncLongCodeSharesConfiguration(),
				electionEventContextPayloadConfiguration(),
				setupComponentLVCCAllowListConfiguration(),
				controlComponentLCCSharePayloadConfiguration(),
				controlComponentPartialDecryptPayloadConfiguration(),
				setupComponentPublicKeysResponsePayloadConfiguration(),
				controlComponenthlVCCPayloadConfiguration(),
				controlComponentlVCCSharePayloadConfiguration()
		);
	}

	private MessageConsumer.Configuration<ControlComponentlVCCSharePayload> controlComponentlVCCSharePayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentlVCCSharePayload.class,
				Context.VOTING_RETURN_CODES_VERIFY_LVCC_SHARE_HASH,
				voteCastReturnCodeService::extractMessageData,
				voteCastReturnCodeService::onControlComponentlVCCSharePayloadResponse,
				voteCastReturnCodeService::deserializeControlComponentLVCCSharePayload,
				true);
	}

	private MessageConsumer.Configuration<ControlComponenthlVCCPayload> controlComponenthlVCCPayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponenthlVCCPayload.class,
				Context.VOTING_RETURN_CODES_CREATE_LVCC_SHARE_HASH,
				voteCastReturnCodeService::extractMessageData,
				voteCastReturnCodeService::onControlComponenthlVCCPayload,
				voteCastReturnCodeService::deserializeControlComponenthlVCCPayload,
				true);
	}

	private MessageConsumer.Configuration<SetupComponentPublicKeysResponsePayload> setupComponentPublicKeysResponsePayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				SetupComponentPublicKeysResponsePayload.class,
				Context.CONFIGURATION_SETUP_COMPONENT_PUBLIC_KEYS,
				setupComponentPublicKeysService::extractMessageData,
				setupComponentPublicKeysService::onResponse,
				setupComponentPublicKeysService::deserialize,
				true);
	}

	private MessageConsumer.Configuration<ControlComponentLCCSharePayload> controlComponentLCCSharePayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentLCCSharePayload.class,
				Context.VOTING_RETURN_CODES_CREATE_LCC_SHARE,
				choiceReturnCodesService::getMessageData,
				choiceReturnCodesService::onLongChoiceReturnCodesSharesResponse,
				choiceReturnCodesService::deserializeLCCSharePayload,
				true);
	}

	private MessageConsumer.Configuration<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloadConfiguration() {
		return new MessageConsumer.Configuration<>(
				ControlComponentPartialDecryptPayload.class,
				Context.VOTING_RETURN_CODES_PARTIAL_DECRYPT_PCC,
				choiceReturnCodesService::getMessageData,
				choiceReturnCodesService::onPartiallyDecryptPccResponse,
				choiceReturnCodesService::deserializePartialDecryptPayload,
				true);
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

	private MessageConsumer.Configuration<MixDecryptOnlineResponsePayload> controlComponentMixDecOnline() {
		return new MessageConsumer.Configuration<>(
				MixDecryptOnlineResponsePayload.class,
				Context.MIXING_TALLY_MIX_DEC_ONLINE,
				mixDecryptOnlineService::extractMessageData,
				mixDecryptOnlineService::onResponse,
				mixDecryptOnlineService::deserialize,
				false);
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
				electionEventContextUploadService::extractMessageData,
				electionEventContextUploadService::onResponse,
				electionEventContextUploadService::deserializePayload,
				true);
	}

	private MessageConsumer.Configuration<LongVoteCastReturnCodesAllowListResponsePayload> setupComponentLVCCAllowListConfiguration() {
		return new MessageConsumer.Configuration<>(
				LongVoteCastReturnCodesAllowListResponsePayload.class,
				Context.CONFIGURATION_SETUP_VOTING_LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST,
				longVoteCastReturnCodesAllowListService::extractMessageData,
				longVoteCastReturnCodesAllowListService::onResponse,
				longVoteCastReturnCodesAllowListService::deserializePayload,
				true);
	}
}
