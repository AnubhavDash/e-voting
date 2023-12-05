/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.service;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement.PrimeGqElementFactory;
import ch.post.it.evoting.evotinglibraries.domain.election.Ballot;
import ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setupvoting.GenVerDatAlgorithm;
import ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setupvoting.GenVerDatOutput;
import ch.post.it.evoting.securedatamanager.shared.domain.VerificationCardSet;
import ch.post.it.evoting.securedatamanager.shared.service.BallotBoxService;
import ch.post.it.evoting.securedatamanager.shared.service.BaseVotingCardSetService;
import ch.post.it.evoting.securedatamanager.shared.service.ElectionEventService;

/**
 * Service that invokes the GenVerDat algorithm described in the cryptographic protocol.
 */
@Service
@ConditionalOnProperty("role.isSetup")
public class GenVerDatService extends BaseVotingCardSetService {

	private static final Logger LOGGER = LoggerFactory.getLogger(GenVerDatService.class);

	private final BallotBoxService ballotBoxService;
	private final GenVerDatAlgorithm genVerDatAlgorithm;
	private final BallotConfigService ballotConfigService;
	private final ElectionEventService electionEventService;
	private final SetupKeyPairService setupKeyPairService;
	private final EncryptionParametersConfigService encryptionParametersConfigService;

	@Value("${choiceCodeGenerationChunkSize:100}")
	private int chunkSize;

	@Autowired
	public GenVerDatService(
			final BallotBoxService ballotBoxService,
			final GenVerDatAlgorithm genVerDatAlgorithm,
			final BallotConfigService ballotConfigService,
			final ElectionEventService electionEventService,
			final SetupKeyPairService setupKeyPairService,
			final EncryptionParametersConfigService encryptionParametersConfigService) {
		this.ballotBoxService = ballotBoxService;
		this.genVerDatAlgorithm = genVerDatAlgorithm;
		this.ballotConfigService = ballotConfigService;
		this.electionEventService = electionEventService;
		this.setupKeyPairService = setupKeyPairService;
		this.encryptionParametersConfigService = encryptionParametersConfigService;
	}

	/**
	 * Invoke the GenVerDat algorithm.
	 */
	public List<GenVerDatOutput> genVerDat(final VerificationCardSet precomputeContext, final int numberOfVotingCardsToGenerate) {
		checkNotNull(precomputeContext);
		checkArgument(numberOfVotingCardsToGenerate >= 0, "The number of voting cards to generate must be positive.");
		checkArgument(chunkSize >= 0, "The chunk size must be positive.");

		final String electionEventId = precomputeContext.electionEventId();
		final String ballotBoxId = precomputeContext.ballotBoxId();
		final String verificationCardSetId = precomputeContext.verificationCardSetId();

		checkArgument(electionEventService.exists(electionEventId), "The election event id does not exist.");

		// Get the setup public key.
		final GqGroup encryptionGroup = encryptionParametersConfigService.loadEncryptionGroup(electionEventId);
		final ElGamalMultiRecipientPublicKey setupPublicKey = setupKeyPairService.load(electionEventId).getPublicKey();

		// Retrieve the encoded and actual voting options.
		final String ballotId = ballotBoxService.getBallotId(ballotBoxId);
		final Ballot ballot = ballotConfigService.getBallot(electionEventId, ballotId);
		final GroupVector<PrimeGqElement, GqGroup> encodedVotingOptions = ballot.getEncodedVotingOptions().stream()
				.map(value -> PrimeGqElementFactory.fromValue(value, encryptionGroup))
				.collect(GroupVector.toGroupVector());
		final List<String> actualVotingOptions = ballot.getActualVotingOptions();
		final List<String> semanticInformation = ballot.getSemanticInformation();

		// Build full-sized chunks (i.e. with `chunkSize` elements)
		final int fullChunkCount = numberOfVotingCardsToGenerate / chunkSize;
		final List<GenVerDatOutput> genVerDatOutputs = IntStream.range(0, fullChunkCount)
				.mapToObj(chunkId -> {

					LOGGER.debug("Generating verification data... [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]", electionEventId,
							verificationCardSetId, chunkId);

					// Generate verification data. Since we chunk the payloads, we are not directly working with the number of eligible voters (N_E),
					// but rather with the chunk size as input of the algorithm.
					final GenVerDatOutput genVerDatOutput =
							genVerDatAlgorithm.genVerDat(chunkSize, encodedVotingOptions, actualVotingOptions, semanticInformation, precomputeContext,
									setupPublicKey);

					LOGGER.info(
							"Successfully generated the verification data. [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]",
							electionEventId, verificationCardSetId, chunkId);

					return genVerDatOutput;
				})
				.collect(Collectors.toCollection(ArrayList::new));

		// Build an eventual last chunk with the remaining elements.
		final int lastChunkSize = numberOfVotingCardsToGenerate % chunkSize;
		if (lastChunkSize > 0) {
			LOGGER.debug("Generating verification data... [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]", electionEventId,
					verificationCardSetId, fullChunkCount);
			genVerDatOutputs.add(
					genVerDatAlgorithm.genVerDat(lastChunkSize, encodedVotingOptions, actualVotingOptions, semanticInformation, precomputeContext,
							setupPublicKey));
			LOGGER.info(
					"Successfully generated the verification data. [electionEventId: {}, verificationCardSetId: {}, chunkId: {}]", electionEventId,
					verificationCardSetId, fullChunkCount);
		}

		LOGGER.info(
				"Successfully executed the GenVerDat algorithm. [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
				verificationCardSetId);

		return genVerDatOutputs;
	}

}

