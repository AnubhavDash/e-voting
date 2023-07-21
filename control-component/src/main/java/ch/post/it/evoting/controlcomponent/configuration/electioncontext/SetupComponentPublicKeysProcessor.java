/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.configuration.electioncontext;

import static ch.post.it.evoting.controlcomponent.ControlComponentsApplicationBootstrap.RABBITMQ_EXCHANGE;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.integerToString;
import static ch.post.it.evoting.domain.SharedQueue.SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN;
import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS;
import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_NUMBER_OF_WRITE_IN_OPTIONS;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SignatureException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponent.CcmjElectionKeysService;
import ch.post.it.evoting.controlcomponent.CcrjReturnCodesKeysService;
import ch.post.it.evoting.controlcomponent.ElectionContextService;
import ch.post.it.evoting.controlcomponent.ElectionEventService;
import ch.post.it.evoting.controlcomponent.ElectionEventState;
import ch.post.it.evoting.controlcomponent.ElectionEventStateService;
import ch.post.it.evoting.controlcomponent.ExactlyOnceCommand;
import ch.post.it.evoting.controlcomponent.ExactlyOnceCommandExecutor;
import ch.post.it.evoting.controlcomponent.Messages;
import ch.post.it.evoting.controlcomponent.SetupComponentPublicKeysService;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.SchnorrProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProof;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.configuration.SetupComponentPublicKeysResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.election.ControlComponentPublicKeys;
import ch.post.it.evoting.evotinglibraries.domain.election.SetupComponentPublicKeys;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

/**
 * Consumes the messages for saving the Setup Component public keys.
 */
@Service
public class SetupComponentPublicKeysProcessor {

	public static final Logger LOGGER = LoggerFactory.getLogger(SetupComponentPublicKeysProcessor.class);

	private final ObjectMapper objectMapper;
	private final RabbitTemplate rabbitTemplate;
	private final ZeroKnowledgeProof zeroKnowledgeProof;
	private final ElectionEventService electionEventService;
	private final ElectionContextService electionContextService;
	private final CcmjElectionKeysService ccmjElectionKeysService;
	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final ElectionEventStateService electionEventStateService;
	private final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor;
	private final CcrjReturnCodesKeysService ccrjReturnCodesKeysService;
	private final SetupComponentPublicKeysService setupComponentPublicKeysService;

	private String responseQueue;

	@Value("${nodeID}")
	private int nodeId;

	public SetupComponentPublicKeysProcessor(
			final ObjectMapper objectMapper,
			final RabbitTemplate rabbitTemplate,
			final ZeroKnowledgeProof zeroKnowledgeProof,
			final ElectionEventService electionEventService,
			final ElectionContextService electionContextService,
			final CcmjElectionKeysService ccmjElectionKeysService,
			final SignatureKeystore<Alias> signatureKeystoreService,
			final ElectionEventStateService electionEventStateService,
			final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor,
			final CcrjReturnCodesKeysService ccrjReturnCodesKeysService,
			final SetupComponentPublicKeysService setupComponentPublicKeysService) {
		this.objectMapper = objectMapper;
		this.rabbitTemplate = rabbitTemplate;
		this.zeroKnowledgeProof = zeroKnowledgeProof;
		this.electionEventService = electionEventService;
		this.electionContextService = electionContextService;
		this.ccmjElectionKeysService = ccmjElectionKeysService;
		this.signatureKeystoreService = signatureKeystoreService;
		this.electionEventStateService = electionEventStateService;
		this.exactlyOnceCommandExecutor = exactlyOnceCommandExecutor;
		this.ccrjReturnCodesKeysService = ccrjReturnCodesKeysService;
		this.setupComponentPublicKeysService = setupComponentPublicKeysService;
	}

	@PostConstruct
	public void initQueue() {
		responseQueue = String.format("%s%s", SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN, nodeId);
	}

	@RabbitListener(queues = SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "${nodeID}", autoStartup = "false")
	public void onMessage(final Message message) throws IOException {
		final String correlationId = message.getMessageProperties().getCorrelationId();
		checkNotNull(correlationId);

		final byte[] messageBytes = message.getBody();
		final SetupComponentPublicKeysPayload setupComponentPublicKeysPayload = objectMapper.readValue(messageBytes,
				SetupComponentPublicKeysPayload.class);
		verifyPayloadSignature(setupComponentPublicKeysPayload);

		final SetupComponentPublicKeys setupComponentPublicKeys = setupComponentPublicKeysPayload.getSetupComponentPublicKeys();

		final String contextId = setupComponentPublicKeysPayload.getElectionEventId();
		LOGGER.info("Received setup component public keys request. [contextId: {}, correlationId: {}, nodeId: {}]", contextId, correlationId, nodeId);

		final ExactlyOnceCommand exactlyOnceCommand = new ExactlyOnceCommand.Builder()
				.setCorrelationId(correlationId)
				.setContextId(contextId)
				.setContext(Context.CONFIGURATION_SETUP_COMPONENT_PUBLIC_KEYS.toString())
				.setTask(() -> createSetupComponentPublicKeysResponse(contextId, setupComponentPublicKeys)).setRequestContent(messageBytes)
				.build();
		final byte[] payloadBytes = exactlyOnceCommandExecutor.process(exactlyOnceCommand);

		final Message responseMessage = Messages.createMessage(correlationId, payloadBytes);

		rabbitTemplate.send(RABBITMQ_EXCHANGE, responseQueue, responseMessage);
		LOGGER.info("Setup component public keys response sent. [contextId: {}, nodeId: {}]", contextId, nodeId);
	}

	private void verifyPayloadSignature(final SetupComponentPublicKeysPayload setupComponentPublicKeysPayload) {
		final String electionEventId = setupComponentPublicKeysPayload.getElectionEventId();

		final CryptoPrimitivesSignature signature = setupComponentPublicKeysPayload.getSignature();

		checkState(signature != null, "The signature of the setup component public keys payload is null. [electionEventId: %s, nodeId: %s]",
				electionEventId, nodeId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentPublicKeys(electionEventId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, setupComponentPublicKeysPayload,
					additionalContextData, signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not verify the signature of the setup component public keys payload. [electionEventId: %s, nodeId: %s]",
							electionEventId, nodeId));
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(ElectionEventContextPayload.class,
					String.format("[electionEventId: %s, nodeId: %s]", electionEventId, nodeId));
		}
	}

	private byte[] createSetupComponentPublicKeysResponse(final String electionEventId, final SetupComponentPublicKeys setupComponentPublicKeys) {
		// Validate election event state. Implicitly checks election event existence.
		final ElectionEventState expectedState = ElectionEventState.INITIAL;
		final ElectionEventState electionEventState = electionEventStateService.getElectionEventState(electionEventId);
		checkState(expectedState.equals(electionEventState),
				"The election event is not in the expected state. [electionEventId: %s, nodeId: %s, expected: %s, actual: %s]", electionEventId,
				nodeId, expectedState, electionEventState);

		// Verify group consistency.
		final GqGroup encryptionGroup = electionEventService.getEncryptionGroup(electionEventId);
		checkState(encryptionGroup.equals(setupComponentPublicKeys.electionPublicKey().getGroup()),
				"The Setup Component encryption group does not match the saved encryption group. [electionEventId: %s, nodeId: %s]", electionEventId,
				nodeId);

		// Verify election event is not over.
		final LocalDateTime electionEventFinishTime = electionContextService.getElectionEventFinishTime(electionEventId);
		checkState(LocalDateTime.now().isBefore(electionEventFinishTime), "The election event is over. [electionEventId: %s, nodeId: %s]",
				electionEventId, nodeId);

		// Verify public keys consistency.
		final List<ControlComponentPublicKeys> controlComponentPublicKeysList = setupComponentPublicKeys.combinedControlComponentPublicKeys();
		final ControlComponentPublicKeys receivedControlComponentPublicKeys = controlComponentPublicKeysList.stream()
				.filter(controlComponentPublicKeys -> controlComponentPublicKeys.nodeId() == nodeId)
				.collect(MoreCollectors.onlyElement());

		final ElGamalMultiRecipientPublicKey ccrjReturnCodesEncryptionPublicKey = ccrjReturnCodesKeysService.getCcrjReturnCodesKeys(electionEventId)
				.ccrjChoiceReturnCodesEncryptionKeyPair().getPublicKey();
		checkState(ccrjReturnCodesEncryptionPublicKey.equals(receivedControlComponentPublicKeys.ccrjChoiceReturnCodesEncryptionPublicKey()),
				"The Setup Component ccrj Return Codes encryption public key does not match the saved ccrj Return Codes encryption public key. [electionEventId: %s, nodeId: %s]",
				electionEventId, nodeId);

		final ElGamalMultiRecipientPublicKey ccmjElectionPublicKey = ccmjElectionKeysService.getCcmjElectionKeyPair(electionEventId).getPublicKey();
		checkState(ccmjElectionPublicKey.equals(receivedControlComponentPublicKeys.ccmjElectionPublicKey()),
				"The Setup Component ccmj election public key does not match the saved ccmj election public key. [electionEventId: %s, nodeId: %s]",
				electionEventId, nodeId);

		// Verify public keys Schnorr proofs.
		verifyCcrjSchnorrProofs(electionEventId, controlComponentPublicKeysList);
		verifyCcmjSchnorrProofs(electionEventId, controlComponentPublicKeysList);
		verifyEB(electionEventId, setupComponentPublicKeys);

		// Save the Setup Component keys.
		setupComponentPublicKeysService.save(electionEventId, setupComponentPublicKeys);
		LOGGER.info("Saved setup component public keys. [electionEventId: {}, nodeId: {}]", electionEventId, nodeId);

		// Update election state to CONFIGURED.
		final ElectionEventState configuredState = ElectionEventState.CONFIGURED;
		electionEventStateService.updateElectionEventState(electionEventId, configuredState);
		LOGGER.info("Updated election event state. [electionEventId: {}, nodeId: {}, state: {}]", electionEventId, nodeId, configuredState);

		final SetupComponentPublicKeysResponsePayload setupComponentPublicKeysResponsePayload = new SetupComponentPublicKeysResponsePayload(nodeId,
				electionEventId);
		try {
			return objectMapper.writeValueAsBytes(setupComponentPublicKeysResponsePayload);
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException(
					String.format("Could not serialize setup component public keys response payload. [electionEventId: %s, nodeId: %s]",
							electionEventId, nodeId), e);
		}
	}

	@SuppressWarnings("java:S117")
	private void verifyCcrjSchnorrProofs(final String electionEventId, final List<ControlComponentPublicKeys> controlComponentPublicKeysList) {
		final List<GroupVector<SchnorrProof, ZqGroup>> ccrjSchnorrProofs = controlComponentPublicKeysList.stream()
				.map(ControlComponentPublicKeys::ccrjSchnorrProofs)
				.toList();
		final List<ElGamalMultiRecipientPublicKey> ccrjChoiceReturnCodesEncryptionPublicKeys = controlComponentPublicKeysList.stream()
				.map(ControlComponentPublicKeys::ccrjChoiceReturnCodesEncryptionPublicKey)
				.toList();

		final int nodesNumber = NODE_IDS.size();
		final String ee = electionEventId;
		final List<List<String>> i_aux = IntStream.range(0, nodesNumber)
				.mapToObj(j -> List.of(ee, "GenKeysCCR", integerToString(j + 1))) // Due to zero indexing.
				.toList();

		final int PHI = MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS;
		IntStream.range(0, PHI)
				.parallel()
				.forEach(i -> {
					final List<Boolean> verifSch_j = IntStream.range(0, nodesNumber)
							.mapToObj(j -> {
								final SchnorrProof pi_pkCCR_j_i = ccrjSchnorrProofs.get(j).get(i);
								final GqElement pkCCR_j_i = ccrjChoiceReturnCodesEncryptionPublicKeys.get(j).get(i);
								final List<String> i_aux_j = i_aux.get(j);

								return zeroKnowledgeProof.verifySchnorrProof(pi_pkCCR_j_i, pkCCR_j_i, i_aux_j);
							})
							.toList();

					final boolean verifSch_1 = verifSch_j.get(0);
					final boolean verifSch_2 = verifSch_j.get(1);
					final boolean verifSch_3 = verifSch_j.get(2);
					final boolean verifSch_4 = verifSch_j.get(3);

					if (!(verifSch_1 && verifSch_2 && verifSch_3 && verifSch_4)) {
						throw new IllegalStateException(
								String.format("Schnorr proofs verification failed. [verifSch_1: %s, verifSch_2: %s, verifSch_3: %s, verifSch_4: %s]",
										verifSch_1, verifSch_2, verifSch_3, verifSch_4));
					}
				});
	}

	@SuppressWarnings("java:S117")
	private void verifyCcmjSchnorrProofs(final String electionEventId, final List<ControlComponentPublicKeys> controlComponentPublicKeysList) {
		final List<GroupVector<SchnorrProof, ZqGroup>> ccmjSchnorrProofs = controlComponentPublicKeysList.stream()
				.map(ControlComponentPublicKeys::ccmjSchnorrProofs)
				.toList();
		final List<ElGamalMultiRecipientPublicKey> ccmjElectionPublicKeys = controlComponentPublicKeysList.stream()
				.map(ControlComponentPublicKeys::ccmjElectionPublicKey)
				.toList();

		final int nodesNumber = NODE_IDS.size();
		final String ee = electionEventId;
		final List<List<String>> i_aux = IntStream.range(0, nodesNumber)
				.mapToObj(j -> List.of(ee, "SetupTallyCCM", integerToString(j + 1))) // Due to zero indexing.
				.toList();

		final int MU = MAXIMUM_NUMBER_OF_WRITE_IN_OPTIONS;
		IntStream.range(0, MU)
				.parallel()
				.forEach(i -> {
					final List<Boolean> verifSch_j = IntStream.range(0, nodesNumber)
							.mapToObj(j -> {
								final SchnorrProof pi_pkCCM_j_i = ccmjSchnorrProofs.get(j).get(i);
								final GqElement pkCCM_j_i = ccmjElectionPublicKeys.get(j).get(i);
								final List<String> i_aux_j = i_aux.get(j);

								return zeroKnowledgeProof.verifySchnorrProof(pi_pkCCM_j_i, pkCCM_j_i, i_aux_j);
							})
							.toList();

					final boolean verifSch_1 = verifSch_j.get(0);
					final boolean verifSch_2 = verifSch_j.get(1);
					final boolean verifSch_3 = verifSch_j.get(2);
					final boolean verifSch_4 = verifSch_j.get(3);

					if (!(verifSch_1 && verifSch_2 && verifSch_3 && verifSch_4)) {
						throw new IllegalStateException(
								String.format("Schnorr proofs verification failed. [verifSch_1: %s, verifSch_2: %s, verifSch_3: %s, verifSch_4: %s]",
										verifSch_1, verifSch_2, verifSch_3, verifSch_4));
					}
				});
	}

	@SuppressWarnings("java:S117")
	private void verifyEB(final String electionEventId, final SetupComponentPublicKeys setupComponentPublicKeys) {
		final ElGamalMultiRecipientPublicKey electoralBoardPublicKey = setupComponentPublicKeys.electoralBoardPublicKey();
		final GroupVector<SchnorrProof, ZqGroup> electoralBoardSchnorrProofs = setupComponentPublicKeys.electoralBoardSchnorrProofs();

		final String ee = electionEventId;
		final int delta = electionContextService.getMaxNumberOfWriteIns(electionEventId);

		final List<String> i_aux_EB = Arrays.asList(ee, "SetupTallyEB");

		for (int i = 0; i < delta; i++) {
			final GqElement EB_pk_i = electoralBoardPublicKey.get(i);
			final SchnorrProof pi_EB_i = electoralBoardSchnorrProofs.get(i);
			final boolean verifSch = zeroKnowledgeProof.verifySchnorrProof(pi_EB_i, EB_pk_i, i_aux_EB);

			if (!verifSch) {
				throw new IllegalStateException(String.format("Schnorr proofs verification failed. [electionEventId: %s]", ee));
			}
		}
	}

}
