/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents.configuration.setupvoting;

import static ch.post.it.evoting.controlcomponents.ControlComponentsApplicationBootstrap.RABBITMQ_EXCHANGE;
import static ch.post.it.evoting.domain.SharedQueue.GEN_ENC_LONG_CODE_SHARES_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.GEN_ENC_LONG_CODE_SHARES_RESPONSE_PATTERN;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SignatureException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.Lock;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.support.locks.LockRegistry;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.commandmessaging.Context;
import ch.post.it.evoting.controlcomponents.CcrjReturnCodesKeys;
import ch.post.it.evoting.controlcomponents.CcrjReturnCodesKeysService;
import ch.post.it.evoting.controlcomponents.ExactlyOnceCommand;
import ch.post.it.evoting.controlcomponents.ExactlyOnceCommandExecutor;
import ch.post.it.evoting.controlcomponents.Messages;
import ch.post.it.evoting.controlcomponents.VerificationCardSetService;
import ch.post.it.evoting.controlcomponents.keymanagement.LockKey;
import ch.post.it.evoting.cryptoprimitives.domain.election.CombinedCorrectnessInformation;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.ControlComponentCodeShare;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SetupComponentVerificationData;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SetupComponentVerificationDataPayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ExponentiationProof;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;

@Service
public class GenEncLongCodeSharesProcessor {

	private static final Logger LOGGER = LoggerFactory.getLogger(GenEncLongCodeSharesProcessor.class);

	@SuppressWarnings("java:S115")
	private static final int l_HB64 = 44;

	private final RabbitTemplate rabbitTemplate;
	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final ObjectMapper objectMapper;
	private final CcrjReturnCodesKeysService ccrjReturnCodesKeysService;
	private final GenEncLongCodeSharesAlgorithm genEncLongCodeSharesAlgorithm;
	private final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor;
	private final RetryableUpdateAllowList retryableUpdateAllowList;

	private String responseQueue;
	@Value("${nodeID}")
	private int nodeId;

	public GenEncLongCodeSharesProcessor(
			final RabbitTemplate rabbitTemplate,
			final SignatureKeystore<Alias> signatureKeystoreService,
			final ObjectMapper objectMapper,
			final CcrjReturnCodesKeysService ccrjReturnCodesKeysService,
			final GenEncLongCodeSharesAlgorithm genEncLongCodeSharesAlgorithm,
			final ExactlyOnceCommandExecutor exactlyOnceCommandExecutor,
			final RetryableUpdateAllowList retryableUpdateAllowList) {
		this.rabbitTemplate = rabbitTemplate;
		this.signatureKeystoreService = signatureKeystoreService;
		this.objectMapper = objectMapper;
		this.ccrjReturnCodesKeysService = ccrjReturnCodesKeysService;
		this.genEncLongCodeSharesAlgorithm = genEncLongCodeSharesAlgorithm;
		this.exactlyOnceCommandExecutor = exactlyOnceCommandExecutor;
		this.retryableUpdateAllowList = retryableUpdateAllowList;
	}

	@PostConstruct
	public void initQueue() {
		responseQueue = String.format("%s%s", GEN_ENC_LONG_CODE_SHARES_RESPONSE_PATTERN, nodeId);
	}

	@RabbitListener(queues = GEN_ENC_LONG_CODE_SHARES_REQUEST_PATTERN + "${nodeID}", autoStartup = "false")
	public void onMessage(final Message message) throws IOException {
		checkNotNull(message);
		checkNotNull(message.getMessageProperties());

		final String correlationId = checkNotNull(message.getMessageProperties().getCorrelationId());
		final byte[] messageBytes = checkNotNull(message.getBody());

		final SetupComponentVerificationDataPayload payload = objectMapper.readValue(messageBytes, SetupComponentVerificationDataPayload.class);
		validateSignature(payload);

		final String electionEventId = payload.getElectionEventId();
		final String verificationCardSetId = payload.getVerificationCardSetId();
		final int chunkId = payload.getChunkId();
		final String contextId = String.join("-", electionEventId, verificationCardSetId, String.valueOf(chunkId));

		LOGGER.info("Received GenEncLongCodeShares request. [contextId: {}, correlationId: {}, chunkId: {}]", contextId, correlationId, chunkId);

		final ExactlyOnceCommand exactlyOnceCommand = new ExactlyOnceCommand.Builder()
				.setCorrelationId(correlationId)
				.setContextId(contextId)
				.setContext(Context.CONFIGURATION_RETURN_CODES_GEN_ENC_LONG_CODE_SHARES.toString())
				.setTask(() -> genEncLongCodeSharesPayload(payload, electionEventId, verificationCardSetId))
				.setRequestContent(messageBytes).build();

		final byte[] payloadBytes = exactlyOnceCommandExecutor.process(exactlyOnceCommand);

		final Message responseMessage = Messages.createMessage(correlationId, payloadBytes);

		rabbitTemplate.send(RABBITMQ_EXCHANGE, responseQueue, responseMessage);

		LOGGER.info("GenEncLongCodeShares response sent. [contextId: {}, correlationId: {}]", contextId, correlationId);
	}

	private byte[] genEncLongCodeSharesPayload(final SetupComponentVerificationDataPayload payload, final String electionEventId,
			final String verificationCardSetId) throws TimeoutException {

		final CcrjReturnCodesKeys ccrjReturnCodesKeys = ccrjReturnCodesKeysService.getCcrjReturnCodesKeys(electionEventId);
		final GqGroup gqGroup = ccrjReturnCodesKeys.ccrjChoiceReturnCodesEncryptionKeyPair().getGroup();

		// Sanity check the partial Choice Return Codes allow list before saving.
		final List<String> payloadAllowList = validateAllowList(payload);
		retryableUpdateAllowList.pessimisticUpdate(payload, payloadAllowList);

		final GenEncLongCodeSharesContext genEncLongCodeSharesContext = new GenEncLongCodeSharesContext.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(verificationCardSetId)
				.setEncryptionGroup(gqGroup)
				.setNodeId(nodeId)
				.setNumberOfVotingOptions(payload.getCombinedCorrectnessInformation().getTotalNumberOfVotingOptions())
				.build();

		final GenEncLongCodeSharesInput genEncLongCodeSharesInput = new GenEncLongCodeSharesInput.Builder()
				.returnCodesGenerationSecretKey(ccrjReturnCodesKeys.ccrjReturnCodesGenerationSecretKey())
				.verificationCardIds(getVerificationCardIDs(payload))
				.verificationCardPublicKeys(getVerificationCardPublicKeys(payload))
				.encryptedHashedPartialChoiceReturnCodes(getEncryptedHashedPartialChoiceReturnCodes(payload))
				.encryptedHashedConfirmationKeys(getEncryptedHashedConfirmationKeys(payload))
				.build();

		final GenEncLongCodeSharesOutput genEncLongCodeSharesOutput = genEncLongCodeSharesAlgorithm.genEncLongCodeShares(genEncLongCodeSharesContext,
				genEncLongCodeSharesInput);

		final ControlComponentCodeSharesPayload controlComponentCodeSharesPayload =
				toControlComponentCodeSharesPayload(electionEventId, verificationCardSetId, gqGroup, payload, genEncLongCodeSharesOutput);

		try {
			return objectMapper.writeValueAsBytes(controlComponentCodeSharesPayload);
		} catch (final JsonProcessingException e) {
			final int chunkId = payload.getChunkId();
			throw new UncheckedIOException(String.format(
					"Could not serialize EncLongCodeShares response payload. [electionEventId: %s, verificationCardSetId: %s,  chunkId: %s]",
					electionEventId, verificationCardSetId, chunkId), e);
		}
	}

	@Service
	static class RetryableUpdateAllowList {

		private final LockRegistry lockRegistry;
		private final VerificationCardSetService verificationCardSetService;

		RetryableUpdateAllowList(
				final LockRegistry lockRegistry,
				final VerificationCardSetService verificationCardSetService) {
			this.lockRegistry = lockRegistry;
			this.verificationCardSetService = verificationCardSetService;
		}

		@Retryable(value = TimeoutException.class, maxAttempts = 500, backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000, random = true))
		void pessimisticUpdate(final SetupComponentVerificationDataPayload payload, final List<String> payloadAllowList)
				throws TimeoutException {

			final String electionEventId = payload.getElectionEventId();
			final String verificationCardSetId = payload.getVerificationCardSetId();
			final int chunkId = payload.getChunkId();
			final CombinedCorrectnessInformation combinedCorrectnessInformation = payload.getCombinedCorrectnessInformation();

			// A node level lock across all instances for this verificationCardSetId.
			final Lock nodeLock = lockRegistry.obtain(LockKey.NODE_KEY.getKey() + "-" + verificationCardSetId);

			final boolean lockAcquired;
			try {
				lockAcquired = nodeLock.tryLock(5, TimeUnit.SECONDS);
			} catch (final InterruptedException e) {
				// Restore thread interrupt status.
				Thread.currentThread().interrupt();

				final String errorMessage = String.format(
						"Interrupted while trying to acquire lock. [electionEventId: %s, verificationCardSetId: %s, chunkId: %s]", electionEventId,
						verificationCardSetId, chunkId);
				throw new IllegalStateException(errorMessage);
			}

			if (lockAcquired) {
				LOGGER.debug("Successfully acquired lock. [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]", electionEventId,
						verificationCardSetId, chunkId);
				try {
					verificationCardSetService.updateAllowList(electionEventId, verificationCardSetId, payloadAllowList,
							combinedCorrectnessInformation);
					LOGGER.info("Updated allowlist. [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]", electionEventId,
							verificationCardSetId, chunkId);
				} finally {
					nodeLock.unlock();
				}
			} else {
				LOGGER.warn("Could not obtain lock during time period. [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]",
						electionEventId, verificationCardSetId, chunkId);
				throw new TimeoutException(
						String.format("Could not obtain lock during time period. [electionEventId: %s, verificationCardSetId: %s, chunkId: %s]",
								electionEventId, verificationCardSetId, chunkId));
			}
		}
	}

	private ControlComponentCodeSharesPayload toControlComponentCodeSharesPayload(final String electionEventId, final String verificationCardSetId,
			final GqGroup gqGroup, final SetupComponentVerificationDataPayload payload, final GenEncLongCodeSharesOutput output) {

		final List<String> vc = getVerificationCardIDs(payload);
		final List<ControlComponentCodeShare> returnCodeGenerationOutputs = new ArrayList<>();

		checkArgument(vc.size() == output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes().size());

		for (int id = 0; id < output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes().size(); id++) {
			final String vc_id = vc.get(id);
			final GqElement voterChoiceReturnCodeGenerationPublicKeys = output.getVoterChoiceReturnCodeGenerationPublicKeys().get(id);
			final GqElement voterVoteCastReturnCodeGenerationPublicKeys = output.getVoterVoteCastReturnCodeGenerationPublicKeys().get(id);
			final ElGamalMultiRecipientCiphertext exponentiatedEncryptedHashedPartialChoiceReturnCodes =
					output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes().get(id);
			final ExponentiationProof proofsCorrectExponentiationPartialChoiceReturnCodes =
					output.getProofsCorrectExponentiationPartialChoiceReturnCodes().get(id);
			final ElGamalMultiRecipientCiphertext exponentiatedEncryptedHashedConfirmationKeys =
					output.getExponentiatedEncryptedHashedConfirmationKeys().get(id);
			final ExponentiationProof proofsCorrectExponentiationConfirmationKeys =
					output.getProofsCorrectExponentiationConfirmationKeys().get(id);

			final ControlComponentCodeShare returnCodeGenerationOutput = new ControlComponentCodeShare(
					vc_id,
					new ElGamalMultiRecipientPublicKey(Collections.singletonList(voterChoiceReturnCodeGenerationPublicKeys)),
					new ElGamalMultiRecipientPublicKey(Collections.singletonList(voterVoteCastReturnCodeGenerationPublicKeys)),
					exponentiatedEncryptedHashedPartialChoiceReturnCodes,
					proofsCorrectExponentiationPartialChoiceReturnCodes,
					exponentiatedEncryptedHashedConfirmationKeys,
					proofsCorrectExponentiationConfirmationKeys);

			returnCodeGenerationOutputs.add(returnCodeGenerationOutput);
		}

		final ControlComponentCodeSharesPayload controlComponentCodeSharesPayload =
				new ControlComponentCodeSharesPayload(electionEventId, verificationCardSetId, payload.getChunkId(), gqGroup,
						returnCodeGenerationOutputs, nodeId);

		final CryptoPrimitivesSignature controlComponentCodeSharesPayloadSignature = getPayloadSignature(controlComponentCodeSharesPayload);
		controlComponentCodeSharesPayload.setSignature(controlComponentCodeSharesPayloadSignature);
		LOGGER.info("Successfully signed control component code shares payload [nodeId: {}, electionEventId: {}, verificationCardSetId: {}]", nodeId,
				electionEventId, verificationCardSetId);

		return controlComponentCodeSharesPayload;
	}

	private List<String> getVerificationCardIDs(final SetupComponentVerificationDataPayload payload) {
		final List<SetupComponentVerificationData> returnCodeGenerationInputs = payload.getSetupComponentVerificationData();

		return returnCodeGenerationInputs.stream().map(SetupComponentVerificationData::verificationCardId).toList();
	}

	private GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> getVerificationCardPublicKeys(final SetupComponentVerificationDataPayload payload) {
		final List<SetupComponentVerificationData> returnCodeGenerationInputs = payload.getSetupComponentVerificationData();

		return returnCodeGenerationInputs.stream().map(SetupComponentVerificationData::verificationCardPublicKey)
				.collect(GroupVector.toGroupVector());
	}

	private GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> getEncryptedHashedPartialChoiceReturnCodes(
			final SetupComponentVerificationDataPayload payload) {
		final List<SetupComponentVerificationData> returnCodeGenerationInputs = payload.getSetupComponentVerificationData();

		return returnCodeGenerationInputs.stream().map(SetupComponentVerificationData::encryptedHashedSquaredPartialChoiceReturnCodes)
				.collect(GroupVector.toGroupVector());
	}

	private GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> getEncryptedHashedConfirmationKeys(
			final SetupComponentVerificationDataPayload payload) {
		final List<SetupComponentVerificationData> returnCodeGenerationInputs = payload.getSetupComponentVerificationData();

		return returnCodeGenerationInputs.stream().map(SetupComponentVerificationData::encryptedHashedSquaredConfirmationKey)
				.collect(GroupVector.toGroupVector());
	}

	private void validateSignature(final SetupComponentVerificationDataPayload payload) {
		final String electionEventId = payload.getElectionEventId();
		final String verificationCardSetId = payload.getVerificationCardSetId();
		final String payloadId = String.format("[electionEventId: %s, verificationCardSetId: %s, chunkID: %s, nodeId: %s]",
				electionEventId, verificationCardSetId, payload.getChunkId(), nodeId);

		final CryptoPrimitivesSignature signature = payload.getSignature();
		checkState(signature != null, "The signature of the setup component verification data payload is null. %s", payloadId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentVerificationData(electionEventId,
				verificationCardSetId);

		LOGGER.info("Checking the signature of payload... {}", payloadId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, payload,
					additionalContextData,
					signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Unable to verify the setup component verification data payload signature. %s", payloadId),
					e);
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(SetupComponentVerificationDataPayload.class, payloadId);
		}

		LOGGER.info("Successfully verified the signature of the setup component verification data payload. {}", payloadId);
	}

	private List<String> validateAllowList(final SetupComponentVerificationDataPayload payload) {
		final List<String> payloadAllowList = payload.getPartialChoiceReturnCodesAllowList();
		final int totalNumberOfVotingOptions = payload.getCombinedCorrectnessInformation().getTotalNumberOfVotingOptions();
		final int numberOfVotingCards = payload.getSetupComponentVerificationData().size();
		checkArgument(totalNumberOfVotingOptions * numberOfVotingCards == payloadAllowList.size(), String.format(
				"The total number of voting options times the number of voting cards must be equal to the size of the partial Choice Return Codes allow list. [voting options: %s, voting cards: %s, allow list: %s]",
				totalNumberOfVotingOptions, numberOfVotingCards, payloadAllowList.size()));
		payloadAllowList.forEach(element -> checkArgument(element.length() == l_HB64, String.format(
				"At least one element in the partial Choice Return Codes allow list has incorrect length. [element: %s, allowed length: %s]", element,
				l_HB64)));
		final ArrayList<String> payloadAllowListCopy = new ArrayList<>(payloadAllowList);
		Collections.sort(payloadAllowListCopy);
		checkArgument(payloadAllowList.equals(payloadAllowListCopy), "The allow list is not lexicographically sorted.");

		return payloadAllowList;
	}

	private CryptoPrimitivesSignature getPayloadSignature(final ControlComponentCodeSharesPayload payload) {
		final String electionEventId = payload.getElectionEventId();
		final String verificationCardSetId = payload.getVerificationCardSetId();

		final Hashable additionalContextData = ChannelSecurityContextData.controlComponentCodeShares(nodeId, electionEventId, verificationCardSetId);

		try {
			final byte[] signature = signatureKeystoreService.generateSignature(payload, additionalContextData);

			return new CryptoPrimitivesSignature(signature);
		} catch (final SignatureException se) {
			final String message = String.format(
					"Failed to generate the control component code shares payload signature [nodeId: %s, electionEventId: %s, verificationCardSetId: %s]",
					nodeId, electionEventId, verificationCardSetId);
			throw new IllegalStateException(message, se);
		}
	}
}
