/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.security.SignatureException;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.exceptions.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesPayloadSignature;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.configuration.ControlComponentPublicKeys;
import ch.post.it.evoting.domain.configuration.ElectionEventContext;
import ch.post.it.evoting.domain.configuration.ElectionEventContextPayload;
import ch.post.it.evoting.domain.configuration.VerificationCardSetContext;
import ch.post.it.evoting.securedatamanager.services.application.service.ElectionEventService;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.votingcardset.VotingCardSetRepository;

@Service
public class ElectoralBoardPersistenceService {
	private static final Logger LOGGER = LoggerFactory.getLogger(ElectoralBoardPersistenceService.class);
	private static final int MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS = 0;

	private final VotingCardSetRepository votingCardSetRepository;
	private final BallotBoxRepository ballotBoxRepository;
	private final ElectionEventContextPayloadService electionEventContextPayloadService;
	private final ElectionEventService electionEventService;
	private final SignatureKeystoreService<Alias> signatureKeystoreServiceSdmConfig;

	public ElectoralBoardPersistenceService(
			final VotingCardSetRepository votingCardSetRepository,
			final BallotBoxRepository ballotBoxRepository,
			final ElectionEventContextPayloadService electionEventContextPayloadService,
			final ElectionEventService electionEventService,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystoreService<Alias> signatureKeystoreServiceSdmConfig) {
		this.votingCardSetRepository = votingCardSetRepository;
		this.ballotBoxRepository = ballotBoxRepository;
		this.electionEventContextPayloadService = electionEventContextPayloadService;
		this.electionEventService = electionEventService;
		this.signatureKeystoreServiceSdmConfig = signatureKeystoreServiceSdmConfig;
	}

	/**
	 * Persists the given inputs in the {@value ElectoralBoardKeyPairPayloadFileRepository#PAYLOAD_FILE_NAME} and {@value
	 * ElectionEventContextPayloadFileRepository#PAYLOAD_FILE_NAME} files.
	 *
	 * @param electionEventId                      the election event id. Must be non-null and a valid UUID.
	 * @param controlComponentPublicKeys           the control component public keys. Must be non-null.
	 * @param choiceReturnCodesEncryptionPublicKey the choice return codes encryption public key. Must be non-null.
	 * @param electionPublicKey                    the election public key. Must be non-null.
	 * @param electoralBoardPublicKey              the electoral board public key. Must be non-null.
	 * @throws FailedValidationException if the election event id is invalid.
	 * @throws NullPointerException      if any of the inputs is null.
	 */
	public void persist(final String electionEventId, final List<ControlComponentPublicKeys> controlComponentPublicKeys,
			final ElGamalMultiRecipientPublicKey choiceReturnCodesEncryptionPublicKey, final ElGamalMultiRecipientPublicKey electionPublicKey,
			final ElGamalMultiRecipientPublicKey electoralBoardPublicKey) {

		validateUUID(electionEventId);
		checkNotNull(controlComponentPublicKeys);
		checkNotNull(choiceReturnCodesEncryptionPublicKey);
		checkNotNull(electionPublicKey);
		checkNotNull(electoralBoardPublicKey);

		final List<VerificationCardSetContext> verificationCardSetContexts = buildVerificationCardSetContexts(electionEventId);

		final LocalDateTime startTime = electionEventService.getDateFrom(electionEventId);
		final LocalDateTime finishTime = electionEventService.getDateTo(electionEventId);

		final ElectionEventContext electionEventContext = new ElectionEventContext(electionEventId, verificationCardSetContexts,
				controlComponentPublicKeys, electoralBoardPublicKey, electionPublicKey, choiceReturnCodesEncryptionPublicKey, startTime,
				finishTime);
		final ElectionEventContextPayload electionEventContextPayload = new ElectionEventContextPayload(electionPublicKey.getGroup(),
				electionEventContext);

		final byte[] signature;
		try {
			signature = signatureKeystoreServiceSdmConfig.generateSignature(electionEventContextPayload,
					ChannelSecurityContextData.publicKeys(electionEventId));
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Could not sign election event context payload. [electionEventId: %s]", electionEventId));
		}
		final CryptoPrimitivesPayloadSignature electionEventContextPayloadSignature = new CryptoPrimitivesPayloadSignature(signature, null);
		electionEventContextPayload.setSignature(electionEventContextPayloadSignature);

		electionEventContextPayloadService.save(electionEventContextPayload);

		LOGGER.info("Election event context payload successfully persisted. [electionEventId: {}]", electionEventId);
	}

	private List<VerificationCardSetContext> buildVerificationCardSetContexts(final String electionEventId) {
		final List<String> votingCardSetIds = votingCardSetRepository.findAllVotingCardSetIds(electionEventId);

		return votingCardSetIds.stream().map(votingCardSetId -> {
			final String verificationCardSetId = votingCardSetRepository.getVerificationCardSetId(votingCardSetId);
			final String ballotBoxId = votingCardSetRepository.getBallotBoxId(votingCardSetId);
			final boolean testBallotBox = ballotBoxRepository.isTestBallotBox(ballotBoxId);
			final int numberOfWriteInFields = MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS;
			return new VerificationCardSetContext(verificationCardSetId, ballotBoxId, testBallotBox, numberOfWriteInFields);
		}).toList();
	}

}
