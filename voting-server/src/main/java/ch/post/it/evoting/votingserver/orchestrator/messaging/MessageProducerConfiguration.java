/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static ch.post.it.evoting.domain.SharedQueue.CONTROL_COMPONENT;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

@Configuration
public class MessageProducerConfiguration {

	@Bean
	public List<MessageProducer.Configuration<?>> messageProducerConfigurations() {
		return List.of(
				controlComponentKeyGenerationRequestPayloadConfiguration(),
				setupComponentVerificationDataPayloadConfiguration(),
				electionEventContextPayloadConfiguration()
		);
	}

	private MessageProducer.Configuration<ControlComponentKeyGenerationRequestPayload> controlComponentKeyGenerationRequestPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				ControlComponentKeyGenerationRequestPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_KEYS_CCR,
				this::getControlComponentKeyGenerationRequestPayloadContextId,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<SetupComponentVerificationDataPayload> setupComponentVerificationDataPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				SetupComponentVerificationDataPayload.class,
				Context.CONFIGURATION_RETURN_CODES_GEN_ENC_LONG_CODE_SHARES,
				this::getSetupComponentVerificationDataPayloadContextId,
				CONTROL_COMPONENT,
				true);
	}

	private MessageProducer.Configuration<ElectionEventContextPayload> electionEventContextPayloadConfiguration() {
		return new MessageProducer.Configuration<>(
				ElectionEventContextPayload.class,
				Context.CONFIGURATION_ELECTION_CONTEXT,
				this::getElectionEventContextPayloadContextId,
				CONTROL_COMPONENT,
				true);
	}

	private String getElectionEventContextPayloadContextId(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);
		return electionEventContextPayload.getElectionEventContext().electionEventId();
	}

	private String getControlComponentKeyGenerationRequestPayloadContextId(
			final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);

		return controlComponentKeyGenerationRequestPayload.electionEventId();
	}

	private String getSetupComponentVerificationDataPayloadContextId(
			final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) {
		checkNotNull(setupComponentVerificationDataPayload);

		final String electionEventId = setupComponentVerificationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVerificationDataPayload.getVerificationCardSetId();
		final int chunkId = setupComponentVerificationDataPayload.getChunkId();

		return String.join("-", electionEventId, verificationCardSetId, String.valueOf(chunkId));
	}
}
