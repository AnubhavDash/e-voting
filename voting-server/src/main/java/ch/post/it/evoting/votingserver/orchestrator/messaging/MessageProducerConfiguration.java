/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.domain.SharedQueue.CONTROL_COMPONENT;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.ContextIdExtractor;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.domain.tally.MixDecryptOnlineRequestPayload;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponenthlVCCRequestPayload;
import ch.post.it.evoting.domain.voting.confirmvote.VotingServerConfirmPayload;
import ch.post.it.evoting.domain.voting.sendvote.CombinedControlComponentPartialDecryptPayload;
import ch.post.it.evoting.domain.voting.sendvote.VotingServerEncryptedVotePayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

@Configuration
public class MessageProducerConfiguration {

	@Bean
	public List<MessageProducer.Configuration<?>> messageProducerConfigurations() {
		return List.of(
				electionEventContextPayloadConfiguration(),
				setupComponentLVCCAllowListConfiguration(),
				controlComponentMixDecOnlineConfiguration(),
				setupComponentPublicKeyPayloadConfiguration(),
				setupComponentVerificationDataPayloadConfiguration(),
				decryptEncryptedPartialChoiceReturnCodesConfiguration(),
				controlComponentKeyGenerationRequestPayloadConfiguration(),
				combinedControlComponentPartialDecryptPayloadConfiguration(),
				votingServerConfirmPayloadConfiguration(),
				controlComponenthlVCCPayloadConfiguration()
		);
	}

	private MessageProducer.Configuration<ControlComponenthlVCCRequestPayload> controlComponenthlVCCPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				ControlComponenthlVCCRequestPayload.class,
				Context.VOTING_RETURN_CODES_VERIFY_LVCC_SHARE_HASH,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<VotingServerConfirmPayload> votingServerConfirmPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				VotingServerConfirmPayload.class,
				Context.VOTING_RETURN_CODES_CREATE_LVCC_SHARE_HASH,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<SetupComponentPublicKeysPayload> setupComponentPublicKeyPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				SetupComponentPublicKeysPayload.class,
				Context.CONFIGURATION_SETUP_COMPONENT_PUBLIC_KEYS,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<CombinedControlComponentPartialDecryptPayload> combinedControlComponentPartialDecryptPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				CombinedControlComponentPartialDecryptPayload.class,
				Context.VOTING_RETURN_CODES_CREATE_LCC_SHARE,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<VotingServerEncryptedVotePayload> decryptEncryptedPartialChoiceReturnCodesConfiguration() {
		return new MessageProducer.Configuration<>(
				VotingServerEncryptedVotePayload.class,
				Context.VOTING_RETURN_CODES_PARTIAL_DECRYPT_PCC,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<ElectionEventContextPayload> electionEventContextPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				ElectionEventContextPayload.class,
				Context.CONFIGURATION_ELECTION_CONTEXT,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<SetupComponentLVCCAllowListPayload> setupComponentLVCCAllowListConfiguration() {
		return new MessageProducer.Configuration<>(
				SetupComponentLVCCAllowListPayload.class,
				Context.CONFIGURATION_SETUP_VOTING_LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<MixDecryptOnlineRequestPayload> controlComponentMixDecOnlineConfiguration() {
		return new MessageProducer.Configuration<>(
				MixDecryptOnlineRequestPayload.class,
				Context.MIXING_TALLY_MIX_DEC_ONLINE,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				false);
	}

	private MessageProducer.Configuration<SetupComponentVerificationDataPayload> setupComponentVerificationDataPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				SetupComponentVerificationDataPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_ENC_LONG_CODE_SHARES,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<ControlComponentKeyGenerationRequestPayload> controlComponentKeyGenerationRequestPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				ControlComponentKeyGenerationRequestPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				ContextIdExtractor::extract,
				CONTROL_COMPONENT,
				true);
	}
}
