/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.mixoffline;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.security.SecureRandom;
import java.security.SignatureException;
import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.exceptions.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientMessage;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.RandomService;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.mixnet.VerifiableShuffle;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.cryptoprimitives.test.tools.TestGroupSetup;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.DecryptionProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.VerifiableDecryptions;
import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.domain.tally.VerifyMixDecHelper;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.application.exception.CheckedIllegalStateException;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotBoxService;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotService;
import ch.post.it.evoting.securedatamanager.tally.MixnetShufflePayloadFileRepository;

class MixOfflineFacadeTest extends TestGroupSetup {

	private static final int UUID_LENGTH = 32;
	private static final RandomService randomService = new RandomService();
	private static String electionEventId;
	private static String ballotBoxId = "ballotBoxId";

	private BallotBoxService ballotBoxService;
	private MixnetShufflePayloadFileRepository shufflepayloadFileRepository;
	private MixOfflineFacade mixFacade;
	private MixDecOfflineService mixDecryptService;
	private SignatureKeystoreService<Alias> signatureKeystoreSdmTallyService;

	@BeforeAll
	static void setUpSuite() {
		electionEventId = genValidUUID();
		ballotBoxId = genValidUUID();
	}

	@BeforeEach
	void setUp() {
		final MixnetFinalPayloadFileRepository finalPayloadFileRepository = mock(MixnetFinalPayloadFileRepository.class);
		final FactorizeService factorizeService = mock(FactorizeService.class);
		final VotePrimeFactorsFileRepository votePrimeFactorsFileRepository = mock(VotePrimeFactorsFileRepository.class);
		final BallotService ballotService = mock(BallotService.class);
		final FactorizedVotesService factorizedVotesService = mock(FactorizedVotesService.class);

		ballotBoxService = mock(BallotBoxService.class);
		shufflepayloadFileRepository = mock(MixnetShufflePayloadFileRepository.class);
		mixDecryptService = mock(MixDecOfflineService.class);
		signatureKeystoreSdmTallyService = mock(SignatureKeystoreService.class);

		mixFacade = new MixOfflineFacade(ballotBoxService, shufflepayloadFileRepository, finalPayloadFileRepository,
				factorizeService, votePrimeFactorsFileRepository, ballotService, mixDecryptService,
				factorizedVotesService, signatureKeystoreSdmTallyService);
	}

	@Test
	void mixFacadeThrowsForInvalidUUID() {
		assertThrows(FailedValidationException.class, () -> mixFacade.mixOffline("", ballotBoxId));
		assertThrows(FailedValidationException.class, () -> mixFacade.mixOffline(electionEventId, ""));
	}

	@Test
	void mixFacadeThrowsWhenBallotBoxIsNotDownloaded() throws ResourceNotFoundException {
		when(ballotBoxService.isDownloaded(ballotBoxId)).thenReturn(false);
		assertThrows(CheckedIllegalStateException.class, () -> mixFacade.mixOffline(electionEventId, ballotBoxId));
	}

	@Test
	void mixFacadeThrowsIllegalStateExceptionWhenCannotSignePayload() throws ResourceNotFoundException, SignatureException {
		final SecureRandom RANDOM = new SecureRandom();
		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(gqGroup);
		final int n = RANDOM.nextInt(4) + 2;
		final int N = 2;
		final int l = 5;
		final int nodeId = Constants.NODE_IDS.last();
		final String ballotId = genValidUUID();

		final VerifyMixDecHelper verifyMixDecOnlineHelper = new VerifyMixDecHelper(gqGroup);
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> ciphertexts = elGamalGenerator.genRandomCiphertextVector(N, l);
		final DecryptionProof decryptionProof = new DecryptionProof(zqGroupGenerator.genRandomZqElementMember(),
				zqGroupGenerator.genRandomZqElementVector(l));
		final VerifiableDecryptions verifiableDecryptions = new VerifiableDecryptions(ciphertexts, GroupVector.of(decryptionProof, decryptionProof));
		final VerifiableShuffle verifiableShuffle = new VerifiableShuffle(ciphertexts, verifyMixDecOnlineHelper.createShuffleArgument(N, l));
		final ElGamalMultiRecipientPublicKey remainingElectionPublicKey = elGamalGenerator.genRandomPublicKey(n);
		final ElGamalMultiRecipientPublicKey previousRemainingElectionPublicKey = elGamalGenerator.genRandomPublicKey(n);
		final ElGamalMultiRecipientPublicKey nodeElectionPublicKey = elGamalGenerator.genRandomPublicKey(n);

		final GroupVector<ElGamalMultiRecipientMessage, GqGroup> decryptedVotes = elGamalGenerator.genRandomMessageVector(N, l);
		final GroupVector<DecryptionProof, ZqGroup> decryptionProofs = GroupVector.of(decryptionProof, decryptionProof);

		final MixnetShufflePayload lastPayload = new MixnetShufflePayload(electionEventId, ballotBoxId, gqGroup, verifiableDecryptions,
				verifiableShuffle, remainingElectionPublicKey, previousRemainingElectionPublicKey, nodeElectionPublicKey, nodeId);

		final MixDecOfflineOutput mixDecOfflineOutput = new MixDecOfflineOutput(verifiableShuffle, decryptedVotes, decryptionProofs);

		when(ballotBoxService.getBallotId(any())).thenReturn(ballotId);
		when(ballotBoxService.isDownloaded(any())).thenReturn(true);
		when(ballotBoxService.updateBallotBoxStatus(any(), eq(BallotBoxStatus.DECRYPTING))).thenReturn(BallotBoxStatus.MIXED);
		when(shufflepayloadFileRepository.getPayload(any(), any(), any(), anyInt())).thenReturn(lastPayload);
		when(mixDecryptService.mixDecOffline(any(), any(), anyInt(), any(), any())).thenReturn(mixDecOfflineOutput);
		when(signatureKeystoreSdmTallyService.generateSignature(any(), any())).thenThrow(SignatureException.class);

		IllegalStateException ex = assertThrows(IllegalStateException.class, () -> mixFacade.mixOffline(electionEventId, ballotBoxId));

		final String expectedMesage = "Failed to sign payload [MixnetFinalPayload, ch.post.it.evoting.cryptoprimitives.hashing.HashableList";
		assertTrue(ex.getMessage().startsWith(expectedMesage));
	}

	private static String genValidUUID() {
		return randomService.genRandomBase16String(UUID_LENGTH).toLowerCase(Locale.ROOT);
	}
}
