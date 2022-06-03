/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.mixoffline;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static ch.post.it.evoting.cryptoprimitives.math.GqElement.GqElementFactory;
import static ch.post.it.evoting.cryptoprimitives.math.GroupVector.toGroupVector;
import static com.google.common.collect.ImmutableList.toImmutableList;

import java.math.BigInteger;
import java.security.SignatureException;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.google.common.collect.ImmutableList;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.cryptoprimitives.domain.election.CombinedCorrectnessInformation;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetFinalPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesPayloadSignature;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientMessage;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.configuration.ElectionEventContext;
import ch.post.it.evoting.domain.configuration.ElectionEventContextPayload;
import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.domain.tally.FactorizedVotesPayload;
import ch.post.it.evoting.securedatamanager.configuration.ElectionEventContextPayloadService;
import ch.post.it.evoting.securedatamanager.services.application.exception.CheckedIllegalStateException;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotBoxService;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotService;
import ch.post.it.evoting.securedatamanager.services.domain.model.mixing.PrimeFactors;

/**
 * Handles the offline mixing steps.
 */
@Service
public class MixOfflineFacade {

	private static final Logger LOGGER = LoggerFactory.getLogger(MixOfflineFacade.class);

	private final BallotBoxService ballotBoxService;
	private final BallotService ballotService;
	private final ElectionEventContextPayloadService electionEventContextPayloadService;
	private final FactorizedVotesService factorizedVotesService;
	private final FactorizeService factorizeService;
	private final MixDecOfflineService mixDecOfflineService;
	private final SignatureKeystoreService<Alias> signatureKeystoreServiceSdmTally;
	private final VerifyMixDecOfflineService verifyMixDecOfflineService;
	private final VotePrimeFactorsFileRepository votePrimeFactorsFileRepository;

	@Autowired
	MixOfflineFacade(final BallotBoxService ballotBoxService, final BallotService ballotService,
			final ElectionEventContextPayloadService electionEventContextPayloadService,
			final FactorizedVotesService factorizedVotesService, final FactorizeService factorizeService,
			final MixDecOfflineService mixDecOfflineService,
			@Qualifier("keystoreServiceSdmTally")
			final SignatureKeystoreService<Alias> signatureKeystoreServiceSdmTally,
			final VerifyMixDecOfflineService verifyMixDecOfflineService,
			final VotePrimeFactorsFileRepository votePrimeFactorsFileRepository) {
		this.ballotBoxService = ballotBoxService;
		this.ballotService = ballotService;
		this.electionEventContextPayloadService = electionEventContextPayloadService;
		this.factorizeService = factorizeService;
		this.factorizedVotesService = factorizedVotesService;
		this.mixDecOfflineService = mixDecOfflineService;
		this.signatureKeystoreServiceSdmTally = signatureKeystoreServiceSdmTally;
		this.verifyMixDecOfflineService = verifyMixDecOfflineService;
		this.votePrimeFactorsFileRepository = votePrimeFactorsFileRepository;
	}

	/**
	 * Coordinates the offline mixing: mixing, decryption, factorisation and persistence.
	 *
	 * @param electionEventId the id of the election event for which we want to mix a ballot box. Must be non-null and a valid UUID.
	 * @param ballotBoxId     the id of the ballot box to mix. Must be non-null and a valid UUID.
	 * @throws ResourceNotFoundException    if no ballot can be found for this ballot box id.
	 * @throws CheckedIllegalStateException if the ballot box has not been downloaded prior.
	 */
	public void mixOffline(final String electionEventId, final String ballotBoxId) throws ResourceNotFoundException, CheckedIllegalStateException {
		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		final String ballotId = ballotBoxService.getBallotId(ballotBoxId);

		if (!ballotBoxService.isDownloaded(ballotBoxId)) {
			throw new CheckedIllegalStateException(String.format(
					"Ballot box has not been downloaded, hence it cannot be mixed. [electionEventId: %s, ballotId: %s, ballotBoxId: %S]",
					electionEventId, ballotId, ballotBoxId));
		}

		final ElectionEventContextPayload electionEventContextPayload = electionEventContextPayloadService.load(electionEventId);
		final boolean signatureValid;
		try {
			signatureValid = signatureKeystoreServiceSdmTally.verifySignature(Alias.SDM_CONFIG, electionEventContextPayload,
					ChannelSecurityContextData.publicKeys(electionEventId), electionEventContextPayload.getSignature().getSignatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not verify the signature of the election event context. [electionEventId: %s]", electionEventId));
		}
		if (!signatureValid) {
			throw new InvalidPayloadSignatureException(ElectionEventContextPayload.class, String.format("[electionEventId: %s]", electionEventId));
		}
		final ElectionEventContext electionEventContext = electionEventContextPayload.getElectionEventContext();
		final int numberOfAllowedWriteInsPlusOne = electionEventContext.getMaxNumberOfWriteInFields() + 1;

		final MixnetShufflePayload lastNodePayload = verifyMixDecOfflineService.verifyMixDecrypt(electionEventId, ballotId, ballotBoxId,
				numberOfAllowedWriteInsPlusOne, electionEventContext);
		LOGGER.info("The online control-component's mixing and decryption proofs are valid. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]",
				electionEventId, ballotId, ballotBoxId);

		ballotBoxService.updateBallotBoxStatus(ballotBoxId, BallotBoxStatus.DECRYPTING);
		LOGGER.info("Mixing and decrypting. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		final MixnetFinalPayload payload = mixDecOfflineService.mixDecrypt(electionEventId, ballotId, ballotBoxId, numberOfAllowedWriteInsPlusOne,
				lastNodePayload);
		LOGGER.info("Successfully mixed the votes and performed the final decryption. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]",
				electionEventId, ballotId, ballotBoxId);

		final GroupVector<ElGamalMultiRecipientMessage, GqGroup> decryptedVotes = payload.getVerifiablePlaintextDecryption().getDecryptedVotes();
		final GroupVector<GqElement, GqGroup> encodedVoterSelections = extractEncodedVoterSelection(decryptedVotes);
		final Ballot ballot = ballotService.getBallot(electionEventId, ballotId);
		final List<GqElement> encodedVotingOptions = getVoteOptions(payload.getEncryptionGroup(), ballot);
		final int numberOfSelections = getNumberOfSelections(ballot);

		final List<PrimeFactors> voterSelections = encodedVoterSelections.stream()
				.map(element -> factorizeService.factorize(element, encodedVotingOptions, numberOfSelections)).collect(toImmutableList());
		LOGGER.info("Voter selections factorized. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		votePrimeFactorsFileRepository.saveDecompressedVotes(voterSelections, electionEventId, ballotId, ballotBoxId);
		LOGGER.info("Decompressed votes persisted. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		LOGGER.info("Persisting factorized votes. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId,
				ballotBoxId);
		final List<List<BigInteger>> votes = voterSelections == null ?
				Collections.emptyList() :
				voterSelections.stream().map(vs -> vs.getFactors().stream().map(GqElement::getValue).toList()).toList();

		final FactorizedVotesPayload factorizedVotesPayload = createFactorizedVotesPayload(electionEventId, ballotBoxId, ballotId, votes);
		factorizedVotesService.save(factorizedVotesPayload);

		ballotBoxService.updateBallotBoxStatus(ballotBoxId, BallotBoxStatus.DECRYPTED);
		LOGGER.info("Updated ballot box status to decrypted. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId,
				ballotBoxId);
	}

	private FactorizedVotesPayload createFactorizedVotesPayload(final String electionEventId, final String ballotBoxId, final String ballotId,
			final List<List<BigInteger>> votes) {
		final FactorizedVotesPayload factorizedVotesPayload = new FactorizedVotesPayload(electionEventId, ballotId, ballotBoxId, votes);
		try {
			final CryptoPrimitivesPayloadSignature signature = new CryptoPrimitivesPayloadSignature(
					signatureKeystoreServiceSdmTally.generateSignature(factorizedVotesPayload,
							ChannelSecurityContextData.decodedVotes(electionEventId, ballotBoxId)), null);
			factorizedVotesPayload.setSignature(signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not sign factorized votes payload. [electionEventId: %s, ballotId: %s, ballotBoxId: %s]", electionEventId,
							ballotId, ballotBoxId));
		}
		return factorizedVotesPayload;
	}

	private GroupVector<GqElement, GqGroup> extractEncodedVoterSelection(final GroupVector<ElGamalMultiRecipientMessage, GqGroup> decryptedVotes) {
		// Currently, we do not support the write-ins and we remove the dummy votes here until processPlaintexts is implemented.
		final GqElement identity = GqElementFactory.fromValue(BigInteger.ONE, decryptedVotes.getGroup());
		final Predicate<GqElement> isNotDummyVote = vote -> !vote.equals(identity);

		return decryptedVotes.stream()
				.map(message -> message.get(0))
				.filter(isNotDummyVote)
				.collect(toGroupVector());
	}

	/**
	 * Computes the allowed number of selections
	 */
	private int getNumberOfSelections(final Ballot ballot) {
		final CombinedCorrectnessInformation combinedCorrectnessInformation = new CombinedCorrectnessInformation(ballot);
		return combinedCorrectnessInformation.getTotalNumberOfSelections();
	}

	private ImmutableList<GqElement> getVoteOptions(final GqGroup encryptionGroup, final Ballot ballot) {
		final List<BigInteger> encodedVotingOptions = ballot.getEncodedVotingOptions();
		return encodedVotingOptions.stream().map(bigInteger -> GqElementFactory.fromValue(bigInteger, encryptionGroup)).collect(toImmutableList());
	}
}
