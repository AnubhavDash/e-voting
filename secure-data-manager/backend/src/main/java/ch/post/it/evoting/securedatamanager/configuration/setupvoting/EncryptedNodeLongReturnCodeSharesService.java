/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkState;

import java.security.SignatureException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.returncodes.ControlComponentCodeShare;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SetupComponentVerificationData;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.infrastructure.cc.PayloadStorageException;
import ch.post.it.evoting.securedatamanager.services.infrastructure.cc.SetupComponentVerificationDataPayloadFileSystemRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.votingcardset.VotingCardSetRepository;

/**
 * Allows to combine the node contributions responses.
 */
@Service
@ConditionalOnProperty("role.isConfig")
public class EncryptedNodeLongReturnCodeSharesService {

	private static final Logger LOGGER = LoggerFactory.getLogger(EncryptedNodeLongReturnCodeSharesService.class);

	private final NodeContributionsResponsesService nodeContributionsResponsesService;
	private final SignatureKeystore<Alias> signatureKeystoreService;

	private final VotingCardSetRepository votingCardSetRepository;

	private final SetupComponentVerificationDataPayloadFileSystemRepository setupComponentVerificationDataPayloadFileSystemRepository;

	public EncryptedNodeLongReturnCodeSharesService(
			final NodeContributionsResponsesService nodeContributionsResponsesService,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystore<Alias> signatureKeystoreService,
			final VotingCardSetRepository votingCardSetRepository,
			final SetupComponentVerificationDataPayloadFileSystemRepository setupComponentVerificationDataPayloadFileSystemRepository) {
		this.nodeContributionsResponsesService = nodeContributionsResponsesService;
		this.signatureKeystoreService = signatureKeystoreService;
		this.votingCardSetRepository = votingCardSetRepository;
		this.setupComponentVerificationDataPayloadFileSystemRepository = setupComponentVerificationDataPayloadFileSystemRepository;
	}

	/**
	 * Loads all node contributions responses into an {@link EncryptedNodeLongReturnCodeShares} for the given {@code electionEventId} and
	 * {@code verificationCardSetId}.
	 *
	 * @param electionEventId       the node contributions responses' election event id. Must be non-null and a valid UUID.
	 * @param verificationCardSetId the node contributions responses' verification card set id. Must be non-null and a valid UUID.
	 * @return an {@link EncryptedNodeLongReturnCodeShares}
	 * @throws FailedValidationException if {@code electionEventId} or {@code verificationCardSetId} is invalid.
	 */
	public EncryptedNodeLongReturnCodeShares load(final String electionEventId, final String verificationCardSetId) {
		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);

		LOGGER.info("Loading the node contributions. [electionEventId: {}, verificationCardSetId: {}]", electionEventId, verificationCardSetId);

		final List<List<ControlComponentCodeSharesPayload>> nodeContributionsResponses =
				nodeContributionsResponsesService.load(electionEventId, verificationCardSetId);

		verifyConsistency(electionEventId, verificationCardSetId, nodeContributionsResponses);

		checkState(nodeContributionsResponses.parallelStream().flatMap(Collection::stream)
						.allMatch(this::verifySignature),
				"All return code generation response payloads must have a valid signature. [electionEventId: {}, verificationCardSetId: {}]",
				electionEventId, verificationCardSetId);

		final List<EncryptedSingleNodeLongReturnCodeShares> encryptedSingleNodeLongReturnCodesGenerationValues = NODE_IDS.stream()
				.parallel()
				.map(nodeId -> {
					final List<String> verificationCardIds = new ArrayList<>();
					final List<ElGamalMultiRecipientCiphertext> partialChoiceReturnCodes = new ArrayList<>();
					final List<ElGamalMultiRecipientCiphertext> confirmationKeys = new ArrayList<>();

					nodeContributionsResponses.stream()
							.flatMap(Collection::stream)
							.filter(controlComponentCodeSharesPayload -> controlComponentCodeSharesPayload.getNodeId() == nodeId)
							.map(ControlComponentCodeSharesPayload::getControlComponentCodeShares)
							.flatMap(Collection::stream)
							.forEach(controlComponentCodeShare -> {
								verificationCardIds.add(controlComponentCodeShare.verificationCardId());
								partialChoiceReturnCodes.add(controlComponentCodeShare.exponentiatedEncryptedPartialChoiceReturnCodes());
								confirmationKeys.add(controlComponentCodeShare.exponentiatedEncryptedConfirmationKey());
							});

					return new EncryptedSingleNodeLongReturnCodeShares.Builder()
							.setNodeId(nodeId)
							.setVerificationCardIds(verificationCardIds)
							.setExponentiatedEncryptedPartialChoiceReturnCodes(partialChoiceReturnCodes)
							.setExponentiatedEncryptedConfirmationKeys(confirmationKeys)
							.build();
				}).toList();

		try {
			final String votingCardSetId = votingCardSetRepository.getVotingCardSetId(verificationCardSetId);
			final int numberOfVotingCards = votingCardSetRepository.getNumberOfVotingCards(electionEventId, votingCardSetId);
			encryptedSingleNodeLongReturnCodesGenerationValues.forEach(e -> checkState(e.getVerificationCardIds().size() == numberOfVotingCards,
					"The number of verification card ids does not match the expected number of voting cards for this verification card set ID. "
							+ "[electionEventId: %s, verificationCardSetId: %s, actualVerificationCardSetIdsCount: %s, expectedVerificationCardSetIdsCount: %s]",
					electionEventId, verificationCardSetId, e.getVerificationCardIds().size(), numberOfVotingCards));
		} catch (final ResourceNotFoundException e) {
			throw new IllegalStateException(String.format(
					"Cannot get the voting card set id. [electionEventId: %s, verificationCardSetId: %s]",
					electionEventId, verificationCardSetId), e);
		}

		LOGGER.info("Node contributions successfully loaded. [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
				verificationCardSetId);

		return new EncryptedNodeLongReturnCodeShares.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(verificationCardSetId)
				.setVerificationCardIds(encryptedSingleNodeLongReturnCodesGenerationValues.get(0).getVerificationCardIds())
				.setNodeReturnCodesValues(encryptedSingleNodeLongReturnCodesGenerationValues)
				.build();
	}

	private void verifyConsistency(final String electionEventId, final String verificationCardSetId,
			final List<List<ControlComponentCodeSharesPayload>> nodeContributionsResponses) {

		if (nodeContributionsResponses.isEmpty()) {
			throw new IllegalStateException(
					String.format("No node contributions responses. [electionEventId: %s, verificationCardSetId: %s]", electionEventId,
							verificationCardSetId));
		}

		checkState(nodeContributionsResponses.parallelStream().flatMap(Collection::stream)
						.allMatch(payload -> electionEventId.equals(payload.getElectionEventId()) && verificationCardSetId.equals(
								payload.getVerificationCardSetId())),
				"All return code generation response payload must be related to the correct election event id and "
						+ "verification card set id. [electionEventId: %s, verificationCardSetId: %s]", electionEventId, verificationCardSetId);

		checkState(IntStream.range(0, nodeContributionsResponses.size()).parallel()
						.allMatch(i -> nodeContributionsResponses.get(i).size() == NODE_IDS.size() && nodeContributionsResponses.get(i).stream()
								.allMatch(nodeContributionResponse -> nodeContributionResponse.getChunkId() == i)),
				"The chunk ID sequence is interrupted or incomplete. [electionEventId: %s, verificationCardSetId: %s]", electionEventId,
				verificationCardSetId);

		verifyConsistencyVerificationCardId(electionEventId, verificationCardSetId, nodeContributionsResponses);
	}

	/**
	 * Verifies:
	 * <ul>
	 *     <li>the verification card ids are unique among the ControlComponentCodeSharesPayload chunks.</li>
	 *     <li>the ControlComponentCodeSharesPayloads' verification card ids have the same content and order across all nodes.</li>
	 *     <li>the verification card ids of the SetupComponentVerificationDataPayload's chunks have the same content and order than the
	 *     verification card ids of the ControlComponentCodeSharesPayload's chunks.</li>
	 * </ul>
	 */
	private void verifyConsistencyVerificationCardId(final String electionEventId, final String verificationCardSetId,
			final List<List<ControlComponentCodeSharesPayload>> nodeContributionsResponses) {
		try {
			final int chunkCount = setupComponentVerificationDataPayloadFileSystemRepository.getCount(electionEventId, verificationCardSetId);
			for (int chunkId = 0; chunkId < chunkCount; chunkId++) {
				final List<String> setupComponentVerificationCardIds = setupComponentVerificationDataPayloadFileSystemRepository.retrieve(
								electionEventId, verificationCardSetId, chunkId)
						.getSetupComponentVerificationData().stream()
						.map(SetupComponentVerificationData::verificationCardId)
						.toList();

				nodeContributionsResponses.get(chunkId)
						.forEach(nodePayload -> {
							final List<String> controlComponentVerificationCardIds = nodePayload.getControlComponentCodeShares().stream()
									.map(ControlComponentCodeShare::verificationCardId)
									.toList();

							checkState(new HashSet<>(controlComponentVerificationCardIds).size() == controlComponentVerificationCardIds.size(),
									"The verification card ids in the ControlComponentCodeSharesPayload contain duplicates. "
											+ "[electionEventId: %s, verificationCardSetId: %s, chunkId: %s, nodeId: %s]",
									electionEventId, verificationCardSetId, nodePayload.getChunkId(), nodePayload.getNodeId());

							checkState(setupComponentVerificationCardIds.equals(controlComponentVerificationCardIds),
									"The ControlComponentCodeSharesPayload does not have the same verification card ids as the SetupComponentVerificationDataPayload. "
											+ "[electionEventId: %s, verificationCardSetId: %s, chunkId: %s, nodeId: %s]",
									electionEventId, verificationCardSetId, nodePayload.getChunkId(), nodePayload.getNodeId());
						});
			}
		} catch (final PayloadStorageException e) {
			throw new IllegalStateException(
					String.format(
							"No chunk count or payload found for the SetupComponentVerificationDataPayload. [electionEventId: %s, verificationCardSetId: %s]",
							electionEventId, verificationCardSetId), e);
		}
	}

	private boolean verifySignature(final ControlComponentCodeSharesPayload payload) {
		final int nodeId = payload.getNodeId();
		final String electionEventId = payload.getElectionEventId();
		final String verificationCardSetId = payload.getVerificationCardSetId();
		final int chunkId = payload.getChunkId();

		final CryptoPrimitivesSignature signature = payload.getSignature();

		checkState(signature != null,
				"The signature of the control component code shares payload is null. [nodeId: %s, electionEventId: %s, verificationCardSetId: %s, chunkId: %s]",
				nodeId, electionEventId, verificationCardSetId, chunkId);

		try {
			return signatureKeystoreService.verifySignature(Alias.getControlComponentByNodeId(nodeId), payload,
					ChannelSecurityContextData.controlComponentCodeShares(nodeId, electionEventId, verificationCardSetId),
					signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format(
					"Cannot verify the signature of the control component code shares payload. [nodeId: %s, electionEventId: %s, verificationCardSetId: %s, chunkId: %s]",
					nodeId, electionEventId, verificationCardSetId, chunkId), e);
		}
	}

}
