/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents.voting.confirmvote;

import static com.google.common.base.Preconditions.checkNotNull;

import java.io.UncheckedIOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponents.CcrjReturnCodesKeysService;
import ch.post.it.evoting.controlcomponents.VerificationCardEntity;
import ch.post.it.evoting.controlcomponents.VerificationCardService;
import ch.post.it.evoting.controlcomponents.voting.ReturnCodesNodeContext;
import ch.post.it.evoting.cryptoprimitives.math.ZqElement;
import ch.post.it.evoting.domain.ContextIds;
import ch.post.it.evoting.domain.voting.confirmvote.ConfirmationKey;
import ch.post.it.evoting.domain.voting.confirmvote.LongVoteCastReturnCodesShare;

@Service
public class LongVoteCastReturnCodesShareService {
	private static final Logger LOGGER = LoggerFactory.getLogger(LongVoteCastReturnCodesShareService.class);
	private final CreateLVCCShareAlgorithm createLVCCShareAlgorithm;
	private final CcrjReturnCodesKeysService ccrjReturnCodesKeysService;
	private final LongVoteCastReturnCodesShareRepository longVoteCastReturnCodesShareRepository;
	private final VerificationCardService verificationCardService;

	private final ObjectMapper objectMapper;

	@Value("${nodeID}")
	private int nodeId;

	public LongVoteCastReturnCodesShareService(
			final CreateLVCCShareAlgorithm createLVCCShareAlgorithm,
			final CcrjReturnCodesKeysService ccrjReturnCodesKeysService,
			final LongVoteCastReturnCodesShareRepository longVoteCastReturnCodesShareRepository,
			final VerificationCardService verificationCardService, ObjectMapper objectMapper) {
		this.createLVCCShareAlgorithm = createLVCCShareAlgorithm;
		this.ccrjReturnCodesKeysService = ccrjReturnCodesKeysService;
		this.longVoteCastReturnCodesShareRepository = longVoteCastReturnCodesShareRepository;
		this.verificationCardService = verificationCardService;
		this.objectMapper = objectMapper;
	}

	LongVoteCastReturnCodesShare computeLVCCShare(final ConfirmationKey confirmationKey, final String requestId) {

		final ContextIds contextIds = confirmationKey.getContextIds();
		final String electionEventId = contextIds.getElectionEventId();
		final String verificationCardSetId = contextIds.getVerificationCardSetId();
		final String verificationCardId = contextIds.getVerificationCardId();

		final ZqElement secretKey = ccrjReturnCodesKeysService.getCcrjReturnCodesKeys(electionEventId).getCcrjReturnCodesGenerationSecretKey();

		// Long Vote Cast Return Code share computation.
		final ReturnCodesNodeContext context = new ReturnCodesNodeContext(nodeId, electionEventId, verificationCardSetId, confirmationKey.getElement()
				.getGroup());
		final CreateLVCCShareAlgorithmOutput createLVCCShareAlgorithmOutput = createLVCCShareAlgorithm.createLVCCShare(confirmationKey.getElement(), secretKey,
				verificationCardId, context);

		return new LongVoteCastReturnCodesShare(UUID.randomUUID(), electionEventId, verificationCardSetId, verificationCardId, requestId, nodeId,
				createLVCCShareAlgorithmOutput.getLongVoteCastReturnCodeShare(), createLVCCShareAlgorithmOutput.getVoterVoteCastReturnCodeGenerationPublicKey(),
				createLVCCShareAlgorithmOutput.getExponentiationProof());
	}

	public void saveLVCCShare(ContextIds contextIds, CreateLVCCShareAlgorithmOutput createLVCCShareAlgorithmOutput) {
		checkNotNull(contextIds);
		checkNotNull(createLVCCShareAlgorithmOutput);

		final VerificationCardEntity verificationCardEntity = verificationCardService.getVerificationCardEntity(contextIds.getVerificationCardId());

		final byte[] longVoteCastReturnCodeShareSerialised;
		final byte[] voterVoteCastReturnCodeGenerationPublicKeySerialised;
		final byte[] exponentiationProofSerialised;
		try {
			longVoteCastReturnCodeShareSerialised = objectMapper.writeValueAsBytes(createLVCCShareAlgorithmOutput.getLongVoteCastReturnCodeShare());
			voterVoteCastReturnCodeGenerationPublicKeySerialised = objectMapper.writeValueAsBytes(createLVCCShareAlgorithmOutput.getVoterVoteCastReturnCodeGenerationPublicKey());
			exponentiationProofSerialised = objectMapper.writeValueAsBytes(createLVCCShareAlgorithmOutput.getExponentiationProof());
		} catch (JsonProcessingException e) {
			throw new UncheckedIOException("Failed to serialize long Vote Cast Return Code Share.", e);
		}

		final LongVoteCastReturnCodesShareEntity longVoteCastReturnCodesShareEntity = new LongVoteCastReturnCodesShareEntity(verificationCardEntity,
				longVoteCastReturnCodeShareSerialised, voterVoteCastReturnCodeGenerationPublicKeySerialised, exponentiationProofSerialised);
		longVoteCastReturnCodesShareRepository.save(longVoteCastReturnCodesShareEntity);
		LOGGER.info("Saved the Long Vote Cast Return Codes Share. [contextIds: {}]", contextIds);
	}
}
