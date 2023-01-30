/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.sendvote;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;

import java.security.SignatureException;
import java.util.List;
import java.util.SortedMap;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.annotations.VisibleForTesting;

import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.ContextIds;
import ch.post.it.evoting.domain.EncryptedVerifiableVote;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.voting.sendvote.CombinedControlComponentPartialDecryptPayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentLCCSharePayload;
import ch.post.it.evoting.domain.voting.sendvote.ControlComponentPartialDecryptPayload;
import ch.post.it.evoting.domain.voting.sendvote.LongChoiceReturnCodesShare;
import ch.post.it.evoting.domain.voting.sendvote.PartiallyDecryptedEncryptedPCC;
import ch.post.it.evoting.domain.voting.sendvote.VotingServerEncryptedVotePayload;
import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.voteverification.domain.model.content.SetupComponentVerificationCardKeystoreEntity;
import ch.post.it.evoting.votingserver.voteverification.infrastructure.remote.MessageBrokerOrchestratorClient;
import ch.post.it.evoting.votingserver.voteverification.service.ReturnCodesMappingTableService;
import ch.post.it.evoting.votingserver.voteverification.service.SetupComponentVerificationCardKeystoreService;

/**
 * Generate the short choice return codes based on the encrypted partial choice return codes - in interaction with the control components.
 */
@Stateless
public class ChoiceReturnCodesService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ChoiceReturnCodesService.class);

	private final ExtractCRCAlgorithm extractCRCAlgorithm;
	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final ReturnCodesMappingTableService returnCodesMappingTableService;
	private final MessageBrokerOrchestratorClient messageBrokerOrchestratorClient;
	private final SetupComponentVerificationCardKeystoreService setupComponentVerificationCardKeystoreService;

	@Inject
	ChoiceReturnCodesService(
			final ExtractCRCAlgorithm extractCRCAlgorithm,
			final SignatureKeystore<Alias> signatureKeystoreService,
			final ReturnCodesMappingTableService returnCodesMappingTableService,
			final MessageBrokerOrchestratorClient messageBrokerOrchestratorClient,
			final SetupComponentVerificationCardKeystoreService setupComponentVerificationCardKeystoreService) {

		this.extractCRCAlgorithm = extractCRCAlgorithm;
		this.signatureKeystoreService = signatureKeystoreService;
		this.returnCodesMappingTableService = returnCodesMappingTableService;
		this.messageBrokerOrchestratorClient = messageBrokerOrchestratorClient;
		this.setupComponentVerificationCardKeystoreService = setupComponentVerificationCardKeystoreService;
	}

	/**
	 * Retrieves the Short Choice Return Codes from the vote with the help of the control components.
	 *
	 * @param encryptedVerifiableVote the encrypted verifiable vote from which to get the Short Choice Return Codes.
	 * @return the Short Choice Return Codes.
	 * @throws ResourceNotFoundException if an error occurs while accessing the database or calling the orchestrator.
	 * @throws IllegalStateException     if an error occurs signing the voting server encrypted vote payload.
	 */
	@SuppressWarnings("java:S117")
	public List<String> retrieveShortChoiceReturnCodes(final EncryptedVerifiableVote encryptedVerifiableVote, final String ballotId)
			throws ResourceNotFoundException {

		final ContextIds contextIds = encryptedVerifiableVote.contextIds();
		final String electionEventId = contextIds.electionEventId();
		final String verificationCardSetId = contextIds.verificationCardSetId();
		final String verificationCardId = contextIds.verificationCardId();

		final SetupComponentVerificationCardKeystoreEntity setupComponentVerificationCardKeystoreEntity = setupComponentVerificationCardKeystoreService.load(
				electionEventId, verificationCardId);
		checkArgument(verificationCardSetId.equals(setupComponentVerificationCardKeystoreEntity.getVerificationCardSetId()));
		checkArgument(verificationCardId.equals(setupComponentVerificationCardKeystoreEntity.getVerificationCardId()));

		LOGGER.debug("Requesting Long Choice Return Codes to the control components... [contextIds: {}]", contextIds);

		// Create and sign VotingServerEncryptedVotePayload with secret signing key.
		final GqGroup gqGroup = encryptedVerifiableVote.encryptedVote().getGroup();
		final VotingServerEncryptedVotePayload votingServerEncryptedVotePayload = new VotingServerEncryptedVotePayload(gqGroup,
				encryptedVerifiableVote);

		final CryptoPrimitivesSignature signature = getPayloadSignature(votingServerEncryptedVotePayload);
		votingServerEncryptedVotePayload.setSignature(signature);

		// Ask the control components to partially decrypt the pCC.
		final List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads = decryptEncryptedPartialChoiceReturnCodes(
				contextIds, votingServerEncryptedVotePayload);

		verifyPCCPayloads(controlComponentPartialDecryptPayloads);

		// Combine response payloads.
		final CombinedControlComponentPartialDecryptPayload combinedPCCPayloads = new CombinedControlComponentPartialDecryptPayload(
				controlComponentPartialDecryptPayloads);

		// Ask the control components to compute the Long Choice Return Codes shares. The DecryptPCC_j will be done at same time by the CCs.
		final List<ControlComponentLCCSharePayload> controlComponentLCCSharePayloads = retrieveLongChoiceReturnCodesShares(contextIds,
				combinedPCCPayloads);

		// Retrieve short Choice Return Codes by combining CCR shares and looking up the CMTable.
		final List<GroupVector<GqElement, GqGroup>> lCCShares = getLCCShares(controlComponentLCCSharePayloads);
		final ExtractCRCContext extractCRCContext = new ExtractCRCContext.Builder()
				.setEncryptionGroup(gqGroup)
				.setElectionEventId(electionEventId)
				.setBallotId(ballotId)
				.build();

		final SortedMap<String, String> CMtable = returnCodesMappingTableService.retrieveReturnCodesMappingTable(verificationCardSetId);
		final ExtractCRCInput extractCRCInput = new ExtractCRCInput.Builder()
				.setLongChoiceReturnCodeShares(lCCShares)
				.setVerificationCardId(verificationCardId)
				.setReturnCodesMappingTable(CMtable)
				.build();

		final ExtractCRCOutput shortChoiceReturnCodesOutput = extractCRCAlgorithm.extractCRC(extractCRCContext, extractCRCInput);
		LOGGER.info("Short Choice Return Codes successfully retrieved. [contextIds: {}]", contextIds);

		return shortChoiceReturnCodesOutput.getShortChoiceReturnCodes();
	}

	private CryptoPrimitivesSignature getPayloadSignature(final VotingServerEncryptedVotePayload payload) {
		final ContextIds contextIds = payload.getEncryptedVerifiableVote().contextIds();

		final Hashable additionalContextData = ChannelSecurityContextData.votingServerEncryptedVote(contextIds.electionEventId(),
				contextIds.verificationCardSetId(), contextIds.verificationCardId());
		try {
			final byte[] signature = signatureKeystoreService.generateSignature(payload, additionalContextData);
			return new CryptoPrimitivesSignature(signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not generate voting server encrypted vote payload signature. [contextIds: %s]", contextIds));
		}
	}

	private void verifyPCCPayloads(final List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads) {
		final boolean isGqGroupEquals = controlComponentPartialDecryptPayloads.stream()
				.map(ControlComponentPartialDecryptPayload::getEncryptionGroup)
				.distinct()
				.count() == 1;

		if (!isGqGroupEquals) {
			throw new IllegalStateException("GqGroup is not identical for all the payloads.");
		}

		final boolean isContextIdsEquals = controlComponentPartialDecryptPayloads.stream()
				.map(ControlComponentPartialDecryptPayload::getPartiallyDecryptedEncryptedPCC)
				.map(PartiallyDecryptedEncryptedPCC::contextIds)
				.distinct()
				.count() == 1;

		if (!isContextIdsEquals) {
			throw new IllegalStateException("ContextIds are not identical for all the payloads.");
		}
	}

	/**
	 * Calls the orchestrator which asks the control components to execute PartialDecryptPCC_j algorithm and collects their contributions.
	 */
	private List<ControlComponentPartialDecryptPayload> decryptEncryptedPartialChoiceReturnCodes(final ContextIds contextIds,
			final VotingServerEncryptedVotePayload votingServerEncryptedVotePayload) throws RetrofitException {

		final String electionEventId = contextIds.electionEventId();
		final String verificationCardSetId = contextIds.verificationCardSetId();
		final String verificationCardId = contextIds.verificationCardId();

		// Call orchestrator.
		final List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads = RetrofitConsumer.processResponse(
				messageBrokerOrchestratorClient.getChoiceReturnCodesPartialDecryptContributions(electionEventId, verificationCardSetId,
						verificationCardId, votingServerEncryptedVotePayload));
		LOGGER.info("Partial decryptions received from the control-components. [contextIds: {}]", contextIds);

		return controlComponentPartialDecryptPayloads;
	}

	/**
	 * Extracts the lCC shares from the contributions.
	 */
	@VisibleForTesting
	List<GroupVector<GqElement, GqGroup>> getLCCShares(final List<ControlComponentLCCSharePayload> longReturnCodesSharePayloads) {
		return longReturnCodesSharePayloads.stream()
				.map(ControlComponentLCCSharePayload::getLongChoiceReturnCodesShare)
				.map(LongChoiceReturnCodesShare::longChoiceReturnCodeShare)
				.toList();
	}

	/**
	 * Asks the control components to compute the Long Choice Return Codes.
	 */
	private List<ControlComponentLCCSharePayload> retrieveLongChoiceReturnCodesShares(final ContextIds contextIds,
			final CombinedControlComponentPartialDecryptPayload combinedControlComponentPartialDecryptPayload) throws ResourceNotFoundException {

		final String electionEventId = contextIds.electionEventId();
		final String verificationCardSetId = contextIds.verificationCardSetId();
		final String verificationCardId = contextIds.verificationCardId();

		final List<ControlComponentLCCSharePayload> controlComponentLCCSharePayloads = RetrofitConsumer.processResponse(
				messageBrokerOrchestratorClient.getLongChoiceReturnCodesContributions(electionEventId, verificationCardSetId, verificationCardId,
						combinedControlComponentPartialDecryptPayload));

		// Choice Return Codes computation response correctly received.
		LOGGER.info("Retrieved the long Choice Return Code shares payloads. [contextIds: {}]", contextIds);
		verifySharesPayloadSignatures(contextIds, controlComponentLCCSharePayloads);

		return controlComponentLCCSharePayloads;
	}

	/**
	 * Verifies the signatures of the received {@link ControlComponentLCCSharePayload}s.
	 */
	private void verifySharesPayloadSignatures(final ContextIds contextIds,
			final List<ControlComponentLCCSharePayload> controlComponentLCCSharePayloads) {
		for (final ControlComponentLCCSharePayload payload : controlComponentLCCSharePayloads) {
			final int nodeId = payload.getLongChoiceReturnCodesShare().nodeId();
			final Hashable additionalContextData = ChannelSecurityContextData.controlComponentLCCShare(nodeId, contextIds.electionEventId(),
					contextIds.verificationCardSetId(), contextIds.verificationCardId());

			final CryptoPrimitivesSignature signature = payload.getSignature();

			checkState(signature != null, "The signature of the long return codes share payload is null. [nodeId: %s, contextIds: %s]",
					nodeId, contextIds);

			final boolean isSignatureValid;
			try {
				isSignatureValid = signatureKeystoreService.verifySignature(Alias.getControlComponentByNodeId(nodeId), payload, additionalContextData,
						signature.signatureContents());
			} catch (final SignatureException e) {
				throw new IllegalStateException(
						String.format("Could not verify the signature of the long return codes share payload. [nodeId: %s, contextIds: %s]",
								nodeId, contextIds));
			}

			if (!isSignatureValid) {
				throw new InvalidPayloadSignatureException(ControlComponentLCCSharePayload.class,
						String.format("[nodeId: %s, contextIds: %s]", nodeId, contextIds));
			}
		}
	}

}
