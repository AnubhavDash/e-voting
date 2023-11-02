/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateBase64Encoded;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SignatureException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponent.CcrjReturnCodesKeys;
import ch.post.it.evoting.controlcomponent.CcrjReturnCodesKeysService;
import ch.post.it.evoting.controlcomponent.ElectionEventService;
import ch.post.it.evoting.controlcomponent.ElectionEventState;
import ch.post.it.evoting.controlcomponent.ElectionEventStateService;
import ch.post.it.evoting.controlcomponent.PCCAllowListEntryEntity;
import ch.post.it.evoting.controlcomponent.VerificationCardSetEntity;
import ch.post.it.evoting.controlcomponent.VerificationCardSetService;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ExponentiationProof;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeShare;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationData;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

@Service
public class GenEncLongCodeSharesProcessor {

	private static final Logger LOGGER = LoggerFactory.getLogger(GenEncLongCodeSharesProcessor.class);

	private final ObjectMapper objectMapper;
	private final ElectionEventService electionEventService;
	private final PCCAllowListEntryService pccAllowListEntryService;
	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final ElectionEventStateService electionEventStateService;
	private final CcrjReturnCodesKeysService ccrjReturnCodesKeysService;
	private final VerificationCardSetService verificationCardSetService;
	private final GenEncLongCodeSharesAlgorithm genEncLongCodeSharesAlgorithm;

	@Value("${nodeID}")
	private int nodeId;

	public GenEncLongCodeSharesProcessor(
			final ObjectMapper objectMapper,
			final ElectionEventService electionEventService,
			final PCCAllowListEntryService pccAllowListEntryService,
			final SignatureKeystore<Alias> signatureKeystoreService,
			final ElectionEventStateService electionEventStateService,
			final CcrjReturnCodesKeysService ccrjReturnCodesKeysService,
			final VerificationCardSetService verificationCardSetService,
			final GenEncLongCodeSharesAlgorithm genEncLongCodeSharesAlgorithm) {
		this.objectMapper = objectMapper;
		this.electionEventService = electionEventService;
		this.pccAllowListEntryService = pccAllowListEntryService;
		this.signatureKeystoreService = signatureKeystoreService;
		this.electionEventStateService = electionEventStateService;
		this.ccrjReturnCodesKeysService = ccrjReturnCodesKeysService;
		this.verificationCardSetService = verificationCardSetService;
		this.genEncLongCodeSharesAlgorithm = genEncLongCodeSharesAlgorithm;
	}

	public byte[] genEncLongCodeSharesPayload(final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) {
		checkNotNull(setupComponentVerificationDataPayload);

		final String electionEventId = setupComponentVerificationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVerificationDataPayload.getVerificationCardSetId();
		final int chunkId = setupComponentVerificationDataPayload.getChunkId();

		checkArgument(electionEventService.exists(electionEventId), "The given election event ID does not exist. [electionEventId: %s]",
				electionEventId);
		checkArgument(chunkId == setupComponentVerificationDataPayload.getChunkId(), "The given payload does not correspond to the given chunkId");

		// Validate election event state.
		final ElectionEventState expectedState = ElectionEventState.INITIAL;
		final ElectionEventState electionEventState = electionEventStateService.getElectionEventState(electionEventId);
		checkState(expectedState.equals(electionEventState),
				"The election event is not in the expected state. [electionEventId: %s, nodeId: %s, expected: %s, actual: %s]", electionEventId,
				nodeId, expectedState, electionEventState);

		final CcrjReturnCodesKeys ccrjReturnCodesKeys = ccrjReturnCodesKeysService.getCcrjReturnCodesKeys(electionEventId);
		final GqGroup gqGroup = ccrjReturnCodesKeys.ccrjChoiceReturnCodesEncryptionKeyPair().getGroup();

		// Sanity check the partial Choice Return Codes allow list before saving.
		final List<String> payloadValidatedAllowList = validateAllowList(setupComponentVerificationDataPayload);

		// Save verification card set if not existing.
		final VerificationCardSetEntity verificationCardSetEntity = verificationCardSetService.getOrCreateVerificationCardSet(electionEventId,
				verificationCardSetId);

		// Save allow list chunk.
		final List<PCCAllowListEntryEntity> partialChoiceReturnCodeAllowList = payloadValidatedAllowList.stream()
				.map(partialChoiceCode -> new PCCAllowListEntryEntity(verificationCardSetEntity, partialChoiceCode, chunkId)).toList();
		pccAllowListEntryService.saveAll(partialChoiceReturnCodeAllowList);
		LOGGER.info("AllowList saved chunk. [electionEventId: {}, verificationCardSetId: {}, nodeId: {}, chunkId: {}]", electionEventId,
				verificationCardSetId, nodeId, chunkId);

		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> encryptedHashedPartialChoiceReturnCodes = getEncryptedHashedPartialChoiceReturnCodes(
				setupComponentVerificationDataPayload);

		final GenEncLongCodeSharesContext genEncLongCodeSharesContext = new GenEncLongCodeSharesContext.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(verificationCardSetId)
				.setEncryptionGroup(gqGroup)
				.setNodeId(nodeId)
				.setNumberOfVotingOptions(encryptedHashedPartialChoiceReturnCodes.getElementSize())
				.build();

		final GenEncLongCodeSharesInput genEncLongCodeSharesInput = new GenEncLongCodeSharesInput.Builder()
				.returnCodesGenerationSecretKey(ccrjReturnCodesKeys.ccrjReturnCodesGenerationSecretKey())
				.verificationCardIds(getVerificationCardIDs(setupComponentVerificationDataPayload))
				.verificationCardPublicKeys(getVerificationCardPublicKeys(setupComponentVerificationDataPayload))
				.encryptedHashedPartialChoiceReturnCodes(encryptedHashedPartialChoiceReturnCodes)
				.encryptedHashedConfirmationKeys(getEncryptedHashedConfirmationKeys(setupComponentVerificationDataPayload))
				.build();

		final GenEncLongCodeSharesOutput genEncLongCodeSharesOutput = genEncLongCodeSharesAlgorithm.genEncLongCodeShares(genEncLongCodeSharesContext,
				genEncLongCodeSharesInput);

		final ControlComponentCodeSharesPayload controlComponentCodeSharesPayload = toControlComponentCodeSharesPayload(electionEventId,
				verificationCardSetId, gqGroup, setupComponentVerificationDataPayload, genEncLongCodeSharesOutput);

		try {
			return objectMapper.writeValueAsBytes(controlComponentCodeSharesPayload);
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException(String.format(
					"Could not serialize EncLongCodeShares response payload. [electionEventId: %s, verificationCardSetId: %s, nodeId: %s,  chunkId: %s]",
					electionEventId, verificationCardSetId, nodeId, chunkId), e);
		}
	}

	public boolean validateSignature(final SetupComponentVerificationDataPayload payload) {
		checkNotNull(payload);

		final String electionEventId = payload.getElectionEventId();
		final String verificationCardSetId = payload.getVerificationCardSetId();
		final String payloadId = String.format("[electionEventId: %s, verificationCardSetId: %s, nodeId: %s, chunkId: %s]", electionEventId,
				verificationCardSetId, nodeId, payload.getChunkId());

		final CryptoPrimitivesSignature signature = payload.getSignature();
		checkState(signature != null, "The signature of the setup component verification data payload is null. %s", payloadId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentVerificationData(electionEventId, verificationCardSetId);

		LOGGER.debug("Checking the signature of payload... {}", payloadId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, payload, additionalContextData,
					signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Unable to verify the setup component verification data payload signature. %s", payloadId),
					e);
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(SetupComponentVerificationDataPayload.class, payloadId);
		}

		LOGGER.info("Successfully verified the signature of the setup component verification data payload. {}", payloadId);

		return isSignatureValid;
	}

	public String getContextId(final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) {
		checkNotNull(setupComponentVerificationDataPayload);

		final String electionEventId = setupComponentVerificationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVerificationDataPayload.getVerificationCardSetId();
		final int chunkId = setupComponentVerificationDataPayload.getChunkId();

		return String.join("-", electionEventId, verificationCardSetId, String.valueOf(chunkId));
	}

	public SetupComponentVerificationDataPayload deserialize(final byte[] messageBytes) {
		checkNotNull(messageBytes);
		final byte[] messageBytesCopy = Arrays.copyOf(messageBytes, messageBytes.length);

		try {
			return objectMapper.readValue(messageBytesCopy, SetupComponentVerificationDataPayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Unable to deserialize Setup Component Verification Data Payload", e);
		}
	}

	private ControlComponentCodeSharesPayload toControlComponentCodeSharesPayload(final String electionEventId, final String verificationCardSetId,
			final GqGroup gqGroup, final SetupComponentVerificationDataPayload payload, final GenEncLongCodeSharesOutput output) {

		final List<String> vc = getVerificationCardIDs(payload);

		checkArgument(vc.size() == output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes().size());

		final List<ControlComponentCodeShare> returnCodeGenerationOutputs = IntStream.range(0,
				output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes().size()).parallel().mapToObj(id -> {
			final String vc_id = vc.get(id);
			final GqElement voterChoiceReturnCodeGenerationPublicKeys = output.getVoterChoiceReturnCodeGenerationPublicKeys().get(id);
			final GqElement voterVoteCastReturnCodeGenerationPublicKeys = output.getVoterVoteCastReturnCodeGenerationPublicKeys().get(id);
			final ElGamalMultiRecipientCiphertext exponentiatedEncryptedHashedPartialChoiceReturnCodes = output.getExponentiatedEncryptedHashedPartialChoiceReturnCodes()
					.get(id);
			final ExponentiationProof proofsCorrectExponentiationPartialChoiceReturnCodes = output.getProofsCorrectExponentiationPartialChoiceReturnCodes()
					.get(id);
			final ElGamalMultiRecipientCiphertext exponentiatedEncryptedHashedConfirmationKeys = output.getExponentiatedEncryptedHashedConfirmationKeys()
					.get(id);
			final ExponentiationProof proofsCorrectExponentiationConfirmationKeys = output.getProofsCorrectExponentiationConfirmationKeys().get(id);

			return new ControlComponentCodeShare(vc_id, new ElGamalMultiRecipientPublicKey(GroupVector.of(voterChoiceReturnCodeGenerationPublicKeys)),
					new ElGamalMultiRecipientPublicKey(GroupVector.of(voterVoteCastReturnCodeGenerationPublicKeys)),
					exponentiatedEncryptedHashedPartialChoiceReturnCodes, exponentiatedEncryptedHashedConfirmationKeys,
					proofsCorrectExponentiationPartialChoiceReturnCodes, proofsCorrectExponentiationConfirmationKeys);
		}).toList();

		final ControlComponentCodeSharesPayload controlComponentCodeSharesPayload = new ControlComponentCodeSharesPayload(electionEventId,
				verificationCardSetId, payload.getChunkId(), gqGroup, returnCodeGenerationOutputs, nodeId);

		final CryptoPrimitivesSignature controlComponentCodeSharesPayloadSignature = getPayloadSignature(controlComponentCodeSharesPayload);
		controlComponentCodeSharesPayload.setSignature(controlComponentCodeSharesPayloadSignature);
		LOGGER.info(
				"Successfully signed control component code shares payload [electionEventId: {}, verificationCardSetId: {}, nodeId: {}, chunkId: {}]",
				electionEventId, verificationCardSetId, nodeId, payload.getChunkId());

		return controlComponentCodeSharesPayload;
	}

	private List<String> getVerificationCardIDs(final SetupComponentVerificationDataPayload payload) {
		final List<SetupComponentVerificationData> returnCodeGenerationInputs = payload.getSetupComponentVerificationData();

		return returnCodeGenerationInputs.stream().parallel()
				.map(SetupComponentVerificationData::verificationCardId)
				.toList();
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

	private List<String> validateAllowList(final SetupComponentVerificationDataPayload payload) {
		final List<String> payloadAllowList = payload.getPartialChoiceReturnCodesAllowList();
		payloadAllowList.stream().parallel()
				.forEach(element -> checkArgument(validateBase64Encoded(element).length() == BASE64_ENCODED_HASH_OUTPUT_LENGTH, String.format(
						"At least one element in the partial Choice Return Codes allow list has incorrect length. [element: %s, allowed length: %s]",
						element, BASE64_ENCODED_HASH_OUTPUT_LENGTH)));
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
					"Failed to generate the control component code shares payload signature [electionEventId: %s, verificationCardSetId: %s, nodeId: %s, chunkId: %s]",
					electionEventId, verificationCardSetId, nodeId, payload.getChunkId());
			throw new IllegalStateException(message, se);
		}
	}
}
