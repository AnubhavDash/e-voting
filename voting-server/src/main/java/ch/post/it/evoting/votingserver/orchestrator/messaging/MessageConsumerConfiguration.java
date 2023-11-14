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
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentLCCSharePayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentPartialDecryptPayload;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.ElectionEventContextUploadService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.EncryptedLongReturnCodeSharesService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.KeyGenerationService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.LongVoteCastReturnCodesAllowListService;
import ch.post.it.evoting.votingserver.processor.SetupComponentPublicKeysService;
import ch.post.it.evoting.votingserver.processor.voting.sendvote.ChoiceReturnCodesService;

@Configuration
public class MessageConsumerConfiguration {

	private final KeyGenerationService keyGenerationService;
	private final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService;
	private final ElectionEventContextUploadService electionEventContextUploadService;
	private final LongVoteCastReturnCodesAllowListService longVoteCastReturnCodesAllowListService;
	private final ChoiceReturnCodesService choiceReturnCodesService;
	private final SetupComponentPublicKeysService setupComponentPublicKeysService;

	public MessageConsumerConfiguration(
			final KeyGenerationService keyGenerationService,
			final EncryptedLongReturnCodeSharesService encryptedLongReturnCodeSharesService,
			final ElectionEventContextUploadService electionEventContextUploadService,
			final LongVoteCastReturnCodesAllowListService longVoteCastReturnCodesAllowListService,
			final ChoiceReturnCodesService choiceReturnCodesService,
			final SetupComponentPublicKeysService setupComponentPublicKeysService) {
		this.keyGenerationService = keyGenerationService;
		this.encryptedLongReturnCodeSharesService = encryptedLongReturnCodeSharesService;
		this.electionEventContextUploadService = electionEventContextUploadService;
		this.longVoteCastReturnCodesAllowListService = longVoteCastReturnCodesAllowListService;
		this.choiceReturnCodesService = choiceReturnCodesService;
		this.setupComponentPublicKeysService = setupComponentPublicKeysService;
	}

	@Bean
	public List<MessageConsumer.Configuration<?>> messageConsumerConfigurations() {
		return List.of(
				keyGenerationConfiguration(),
				genEncLongCodeSharesConfiguration(),
				electionEventContextPayloadConfiguration(),
				setupComponentLVCCAllowListConfiguration(),
				controlComponentPartialDecryptPayloadConfiguration(),
				controlComponentLCCSharePayloadConfiguration(),
				setupComponentPublicKeysResponsePayloadConfiguration()
		);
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
