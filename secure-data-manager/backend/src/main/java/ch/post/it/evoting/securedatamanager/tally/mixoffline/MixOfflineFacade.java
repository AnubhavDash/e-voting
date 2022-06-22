/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.mixoffline;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.math.BigInteger;
import java.security.SignatureException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.google.common.annotations.VisibleForTesting;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.ControlComponentShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.TallyComponentShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.configuration.ElectionEventContext;
import ch.post.it.evoting.domain.configuration.ElectionEventContextPayload;
import ch.post.it.evoting.domain.configuration.VerificationCardSetContext;
import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.domain.tally.TallyComponentVotesPayload;
import ch.post.it.evoting.securedatamanager.configuration.ElectionEventContextPayloadService;
import ch.post.it.evoting.securedatamanager.services.application.exception.CheckedIllegalStateException;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotBoxService;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;

/**
 * Handles the offline mixing steps.
 */
@Service
@ConditionalOnProperty("role.isTally")
public class MixOfflineFacade {

	private static final Logger LOGGER = LoggerFactory.getLogger(MixOfflineFacade.class);

	private final BallotBoxService ballotBoxService;
	private final ProcessPlaintextsService processPlaintextsService;
	private final ElectionEventContextPayloadService electionEventContextPayloadService;
	private final TallyComponentVotesService tallyComponentVotesService;
	private final MixDecOfflineService mixDecOfflineService;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally;
	private final VerifyMixDecOfflineService verifyMixDecOfflineService;
	private final BallotBoxRepository ballotBoxRepository;

	@Autowired
	MixOfflineFacade(final BallotBoxService ballotBoxService,
			final ProcessPlaintextsService processPlaintextsService,
			final ElectionEventContextPayloadService electionEventContextPayloadService,
			final TallyComponentVotesService tallyComponentVotesService,
			final MixDecOfflineService mixDecOfflineService,
			@Qualifier("keystoreServiceSdmTally")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally,
			final VerifyMixDecOfflineService verifyMixDecOfflineService,
			final BallotBoxRepository ballotBoxRepository) {
		this.ballotBoxService = ballotBoxService;
		this.processPlaintextsService = processPlaintextsService;
		this.electionEventContextPayloadService = electionEventContextPayloadService;
		this.tallyComponentVotesService = tallyComponentVotesService;
		this.mixDecOfflineService = mixDecOfflineService;
		this.signatureKeystoreServiceSdmTally = signatureKeystoreServiceSdmTally;
		this.verifyMixDecOfflineService = verifyMixDecOfflineService;
		this.ballotBoxRepository = ballotBoxRepository;
	}

	/**
	 * Coordinates the offline mixing: mixing, decryption, factorisation and persistence.
	 *
	 * @param electionEventId                the id of the election event for which we want to mix a ballot box. Must be non-null and a valid UUID.
	 * @param ballotBoxId                    the id of the ballot box to mix. Must be non-null and a valid UUID.
	 * @param electoralBoardMembersPasswords the list of electoral board members' password. Not null
	 * @throws ResourceNotFoundException    if no ballot can be found for this ballot box id.
	 * @throws CheckedIllegalStateException if the ballot box has not been downloaded prior.
	 */
	public void mixOffline(final String electionEventId, final String ballotBoxId, final List<char[]> electoralBoardMembersPasswords)
			throws ResourceNotFoundException, CheckedIllegalStateException {
		validateUUID(electionEventId);
		validateUUID(ballotBoxId);
		checkNotNull(electoralBoardMembersPasswords);
		checkArgument(electoralBoardMembersPasswords.size() >= 2);

		final String ballotId = ballotBoxService.getBallotId(ballotBoxId);
		final ElectionEventContextPayload electionEventContextPayload = electionEventContextPayloadService.load(electionEventId);

		validateConsistency(electionEventId, ballotBoxId, ballotId);

		final CryptoPrimitivesSignature signature = electionEventContextPayload.getSignature();

		checkState(signature != null, "The signature of the election event context payload is null. [electionEventId: %s]", electionEventId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentPublicKeys(electionEventId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreServiceSdmTally.verifySignature(Alias.SDM_CONFIG, electionEventContextPayload,
					additionalContextData, signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not verify the signature of the election event context. [electionEventId: %s]", electionEventId));
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(ElectionEventContextPayload.class,
					String.format("[electionEventId: %s]", electionEventId));
		}

		final ElectionEventContext electionEventContext = electionEventContextPayload.getElectionEventContext();
		final int numberOfAllowedWriteInsPlusOne = electionEventContext.getMaxNumberOfWriteInFields() + 1;

		final ControlComponentShufflePayload lastNodePayload = verifyMixDecOfflineService.verifyMixDecrypt(electionEventId, ballotId, ballotBoxId,
				numberOfAllowedWriteInsPlusOne, electionEventContext);
		LOGGER.info("The online control-component's mixing and decryption proofs are valid. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]",
				electionEventId, ballotId, ballotBoxId);

		ballotBoxService.updateBallotBoxStatus(ballotBoxId, BallotBoxStatus.DECRYPTING);
		LOGGER.info("Mixing and decrypting. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		final TallyComponentShufflePayload payload = mixDecOfflineService.mixDecrypt(electionEventId, ballotId, ballotBoxId,
				numberOfAllowedWriteInsPlusOne,
				lastNodePayload, electoralBoardMembersPasswords);
		LOGGER.info("Successfully mixed the votes and performed the final decryption. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]",
				electionEventId, ballotId, ballotBoxId);

		final GroupVector<GroupVector<PrimeGqElement, GqGroup>, GqGroup> voterSelections = processPlaintextsService.processPlaintexts(electionEventId, ballotId, ballotBoxId,
				numberOfAllowedWriteInsPlusOne, payload, electionEventContext);
		LOGGER.info("Voter selections factorized. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		final TallyComponentVotesPayload tallyComponentVotesPayload = createTallyComponentVotesPayload(electionEventId, ballotBoxId, ballotId, voterSelections);
		tallyComponentVotesService.save(tallyComponentVotesPayload);
		LOGGER.info("Persisted tally component votes. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId, ballotBoxId);

		ballotBoxService.updateBallotBoxStatus(ballotBoxId, BallotBoxStatus.DECRYPTED);
		LOGGER.info("Updated ballot box status to decrypted. [electionEventId: {}, ballotId: {}, ballotBoxId: {}]", electionEventId, ballotId,
				ballotBoxId);
	}

	private TallyComponentVotesPayload createTallyComponentVotesPayload(final String electionEventId, final String ballotBoxId, final String ballotId,
			final  GroupVector<GroupVector<PrimeGqElement, GqGroup>, GqGroup> voterSelections) {
		final List<List<BigInteger>> votes = voterSelections.stream()
				.map(vs -> vs.stream()
						.map(PrimeGqElement::getValue)
						.toList())
				.toList();
		final TallyComponentVotesPayload tallyComponentVotesPayload = new TallyComponentVotesPayload(electionEventId, ballotId, ballotBoxId, votes);

		final Hashable additionalContextData = ChannelSecurityContextData.tallyComponentVotes(electionEventId, ballotBoxId);

		try {
			final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature(
					signatureKeystoreServiceSdmTally.generateSignature(tallyComponentVotesPayload, additionalContextData));
			tallyComponentVotesPayload.setSignature(signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not sign tally component votes payload. [electionEventId: %s, ballotId: %s, ballotBoxId: %s]",
							electionEventId, ballotId, ballotBoxId));
		}

		return tallyComponentVotesPayload;
	}

	private void validateConsistency(final String electionEventId, final String ballotBoxId, final String ballotId)
			throws ResourceNotFoundException, CheckedIllegalStateException {

		if (!ballotBoxService.isDownloaded(ballotBoxId)) {
			throw new CheckedIllegalStateException(String.format(
					"Ballot box has not been downloaded, hence it cannot be mixed. [electionEventId: %s, ballotId: %s, ballotBoxId: %S]",
					electionEventId, ballotId, ballotBoxId));
		}

		validateMixIsAllowed(electionEventId, ballotBoxId, LocalDateTime::now);
		validateBallotBoxConsistency(electionEventId);
	}

	@VisibleForTesting
	void validateMixIsAllowed(final String electionEventId, final String ballotBoxId, final Supplier<LocalDateTime> now) {
		final int gracePeriod = ballotBoxRepository.getGracePeriod(ballotBoxId);
		final boolean isTestBallotBox = ballotBoxRepository.isTestBallotBox(ballotBoxId);
		final ElectionEventContext electionEventContext = electionEventContextPayloadService.load(electionEventId).getElectionEventContext();

		final boolean afterGracePeriod = now.get().isAfter(electionEventContext.finishTime().plusSeconds(gracePeriod));

		// Test ballot boxes can be mixed and decrypted at any time. Real ballot boxes can be mixed and decrypted only after the election event period ended.
		checkState(isTestBallotBox || afterGracePeriod,
				"The ballot box can not be mixed. [isTestBallotBox: %s, finishTime: %s, electionEventId: %s, ballotBoxId: %s]",
				isTestBallotBox, electionEventContext.finishTime(), electionEventId, ballotBoxId);
	}

	@VisibleForTesting
	void validateBallotBoxConsistency(final String electionEventId) {
		final List<String> ballotBoxIdsFromContext = electionEventContextPayloadService.load(electionEventId).getElectionEventContext()
				.verificationCardSetContexts().stream()
				.map(VerificationCardSetContext::ballotBoxId)
				.toList();

		final List<String> ballotBoxIdsFromDb = ballotBoxService.getBallotBoxesId(electionEventId);

		final boolean isCountEquals = ballotBoxIdsFromDb.size() == ballotBoxIdsFromContext.size();
		checkState(isCountEquals,
				"The number of ballot boxes in the DB and in the context mismatch. [electionEventId: %s, dbCount: %s, contextCount: %s]",
				electionEventId, ballotBoxIdsFromDb.size(), ballotBoxIdsFromContext.size());

		final Set<String> uniqueBallotBoxIdsFromContext = new HashSet<>(ballotBoxIdsFromContext);
		final Set<String> uniqueBallotBoxIdsFromDb = new HashSet<>(ballotBoxIdsFromDb);

		final boolean isDuplicateValuePresent = ballotBoxIdsFromDb.size() == uniqueBallotBoxIdsFromContext.size()
				&& uniqueBallotBoxIdsFromDb.size() == ballotBoxIdsFromContext.size();
		checkState(isDuplicateValuePresent, "There are duplicate values. [electionEventId: %s, dbContent: %s, contextContent: %s]",
				electionEventId, ballotBoxIdsFromDb, ballotBoxIdsFromContext);

		final boolean isIdsStrictlyEqual = uniqueBallotBoxIdsFromContext.equals(uniqueBallotBoxIdsFromDb);
		checkState(isIdsStrictlyEqual,
				"The ballot boxes are not the same in the DB and in the context. [electionEventId: %s, dbContent: %s, contextContent: %s]",
				electionEventId, uniqueBallotBoxIdsFromDb, uniqueBallotBoxIdsFromContext);
	}
}
