/*
 * (c) Copyright 2022 Swiss Post Ltd
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static com.google.common.base.Preconditions.checkState;

import java.math.BigInteger;
import java.security.SignatureException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.exceptions.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesPayloadSignature;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.configuration.ReturnCodesMappingTablePayload;
import ch.post.it.evoting.domain.configuration.VoterReturnCodes;
import ch.post.it.evoting.domain.configuration.VoterReturnCodesPayload;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotService;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.votingcardset.VotingCardSetRepository;
import ch.post.it.evoting.securedatamanager.task.ExecutionTaskService;
import ch.post.it.evoting.securedatamanager.task.ExecutionTaskType;

@Service
public class ReturnCodesPayloadsGenerationService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ReturnCodesPayloadsGenerationService.class);

	private final BallotService ballotService;
	private final BallotBoxRepository ballotBoxRepository;
	private final ExecutionTaskService executionTaskService;
	private final VotingCardSetRepository votingCardSetRepository;
	private final ReturnCodesGenerationService returnCodesGenerationService;
	private final ReturnCodesPayloadsPersistenceService returnCodesPayloadsPersistenceService;
	private final SignatureKeystoreService<Alias> signatureKeystoreService;

	public ReturnCodesPayloadsGenerationService(
			final BallotService ballotService,
			final BallotBoxRepository ballotBoxRepository,
			final ExecutionTaskService executionTaskService,
			final VotingCardSetRepository votingCardSetRepository,
			final ReturnCodesGenerationService returnCodesGenerationService,
			final ReturnCodesPayloadsPersistenceService returnCodesPayloadsPersistenceService,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystoreService<Alias> signatureKeystoreService) {
		this.ballotService = ballotService;
		this.ballotBoxRepository = ballotBoxRepository;
		this.executionTaskService = executionTaskService;
		this.votingCardSetRepository = votingCardSetRepository;
		this.returnCodesGenerationService = returnCodesGenerationService;
		this.returnCodesPayloadsPersistenceService = returnCodesPayloadsPersistenceService;
		this.signatureKeystoreService = signatureKeystoreService;
	}

	/**
	 * Generates and persists on the file system the following payloads:
	 * <ul>
	 *     <li>Return Codes Mapping Table payload</li>
	 *     <li>Voter Return Codes payload</li>
	 * </ul>
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @param votingCardSetId the voting card set id. Must be non-null and a valid UUID.
	 * @throws NullPointerException      if {@code electionEventId} or {@code votingCardSetId} is null.
	 * @throws FailedValidationException if {@code electionEventId} or {@code votingCardSetId} is invalid.
	 */
	public void generate(final String electionEventId, final String votingCardSetId) {
		validateUUID(electionEventId);
		validateUUID(votingCardSetId);

		executionTaskService.executeTask(votingCardSetId, ExecutionTaskType.RETURN_CODES_PAYLOADS, "Return codes payloads generation task",
				() -> generateAndSavePayloads(electionEventId, votingCardSetId));
	}

	/**
	 * This method is asynchronously executed through the {@link ExecutionTaskService}.
	 */
	private void generateAndSavePayloads(final String electionEventId, final String votingCardSetId) {
		LOGGER.info("Generating return codes payloads... [electionEventId: {}, votingCardSetId: {}]", electionEventId, votingCardSetId);

		// ReturnCodesGenerationOutput
		final ReturnCodesGenerationOutput returnCodesGenerationOutput = returnCodesGenerationService.generate(electionEventId, votingCardSetId);

		// Return Codes Mapping Table payload
		final ReturnCodesMappingTablePayload returnCodesMappingTablePayload = new ReturnCodesMappingTablePayload.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(returnCodesGenerationOutput.getVerificationCardSetId())
				.setReturnCodesMappingTable(returnCodesGenerationOutput.getReturnCodesMappingTable())
				.build();

		final CryptoPrimitivesPayloadSignature signature =
				signPayload(returnCodesMappingTablePayload, electionEventId, returnCodesGenerationOutput.getVerificationCardSetId());

		returnCodesMappingTablePayload.setSignature(signature);

		LOGGER.info("Successfully signed return codes mapping table payload [electionEventId: {}, verificationCardSetId: {}]",
				electionEventId, returnCodesGenerationOutput.getVerificationCardSetId());

		// Voter Return Codes payload
		final Ballot ballot = getBallot(electionEventId, votingCardSetId);
		final List<BigInteger> encodedVotingOptions = ballot.getEncodedVotingOptions();
		final List<String> verificationCardIds = returnCodesGenerationOutput.getVerificationCardIds();
		final List<String> shortVoteCastReturnCodes = returnCodesGenerationOutput.getShortVoteCastReturnCodes();
		final List<List<String>> shortChoiceReturnCodesList = returnCodesGenerationOutput.getShortChoiceReturnCodes();

		final List<VoterReturnCodes> voterReturnCodes = IntStream.range(0, verificationCardIds.size())
				.mapToObj(i -> {
					final List<String> shortChoiceReturnCodes = shortChoiceReturnCodesList.get(i);

					// Keep the encoded voting options order in choiceReturnCodesToEncodedVotingOptions map
					final Map<String, Integer> choiceReturnCodesToEncodedVotingOptions = new LinkedHashMap<>();
					for (int j = 0; j < encodedVotingOptions.size(); j++) {
						choiceReturnCodesToEncodedVotingOptions.put(shortChoiceReturnCodes.get(j), encodedVotingOptions.get(j).intValue());
					}

					return new VoterReturnCodes.Builder()
							.setVerificationCardId(verificationCardIds.get(i))
							.setVoteCastReturnCode(shortVoteCastReturnCodes.get(i))
							.setChoiceReturnCodesToEncodedVotingOptions(choiceReturnCodesToEncodedVotingOptions)
							.build();
				}).collect(Collectors.toList());

		final VoterReturnCodesPayload voterReturnCodesPayload = new VoterReturnCodesPayload.Builder()
				.setElectionEventId(electionEventId)
				.setVerificationCardSetId(returnCodesGenerationOutput.getVerificationCardSetId())
				.setVoterReturnCodes(voterReturnCodes)
				.build();

		// Persist the payloads
		returnCodesPayloadsPersistenceService.save(electionEventId, votingCardSetId, returnCodesMappingTablePayload, voterReturnCodesPayload);

		LOGGER.info("Return codes payloads are successfully generated and persisted. [electionEventId: {}, votingCardSetId: {}]", electionEventId,
				votingCardSetId);
	}

	private CryptoPrimitivesPayloadSignature signPayload(final ReturnCodesMappingTablePayload payload, final String electionEventId,
			final String verificationCardSetId) {
		final Hashable additionalContextData = ChannelSecurityContextData.cmTable(electionEventId, verificationCardSetId);

		try {
			final byte[] signature = signatureKeystoreService.generateSignature(payload, additionalContextData);

			return new CryptoPrimitivesPayloadSignature(signature, null);

		} catch (final SignatureException se) {
			final String message = String.format(
					"Failed to sign the return codes mapping table payload [electionEventId: %s, verificationCardSetId: %s]",
					electionEventId, verificationCardSetId);
			throw new IllegalStateException(message, se);
		}
	}

	private Ballot getBallot(final String electionEventId, final String votingCardSetId) {
		final String ballotBoxId = votingCardSetRepository.getBallotBoxId(votingCardSetId);
		checkState(ballotBoxId != null, "No ballot box found for voting card set. [votingCardSetId: %s]", votingCardSetId);
		final String ballotId = ballotBoxRepository.getBallotId(ballotBoxId);
		checkState(ballotId != null, "No ballot found for ballot box. [ballotBoxId: %s]", ballotBoxId);
		return ballotService.getBallot(electionEventId, ballotId);
	}

}
