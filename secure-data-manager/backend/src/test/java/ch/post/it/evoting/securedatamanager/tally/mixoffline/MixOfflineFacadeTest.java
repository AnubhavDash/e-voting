/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.mixoffline;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.URL;
import java.security.SignatureException;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetInitialPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.exceptions.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.math.RandomService;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.domain.configuration.ElectionEventContextPayload;
import ch.post.it.evoting.securedatamanager.configuration.ElectionEventContextPayloadService;
import ch.post.it.evoting.securedatamanager.services.application.exception.CheckedIllegalStateException;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotBoxService;
import ch.post.it.evoting.securedatamanager.services.application.service.BallotService;
import ch.post.it.evoting.securedatamanager.tally.MixnetInitialPayloadFileRepository;
import ch.post.it.evoting.securedatamanager.tally.MixnetShufflePayloadFileRepository;

class MixOfflineFacadeTest {

	private static final int UUID_LENGTH = 32;
	private static final RandomService randomService = new RandomService();
	private static String electionEventId;
	private static String ballotBoxId;
	private static String ballotId;
	private static ElectionEventContextPayload electionEventContextPayload;
	private static MixnetInitialPayload responseMixnetInitialPayload;
	private static List<MixnetShufflePayload> responseMixnetShufflePayloads;

	private BallotBoxService ballotBoxService;
	private MixnetInitialPayloadFileRepository mixnetInitialPayloadFileRepository;
	private MixnetShufflePayloadFileRepository mixnetShufflePayloadFileRepository;
	private ElectionEventContextPayloadService electionEventContextPayloadService;
	private VerifyMixDecOfflineAlgorithm verifyMixDecOfflineAlgorithm;
	private SignatureKeystoreService<Alias> signatureKeystoreSdmTallyService;
	private MixOfflineFacade mixFacade;

	@BeforeAll
	static void setUpSuite() {
		electionEventId = genValidUUID();
		ballotBoxId = genValidUUID();
		ballotId = genValidUUID();
	}

	@BeforeEach
	void setUp() throws IOException {
		ballotBoxService = mock(BallotBoxService.class);
		electionEventContextPayloadService = mock(ElectionEventContextPayloadService.class);
		mixnetInitialPayloadFileRepository = mock(MixnetInitialPayloadFileRepository.class);
		mixnetShufflePayloadFileRepository = mock(MixnetShufflePayloadFileRepository.class);
		signatureKeystoreSdmTallyService = mock(SignatureKeystoreService.class);
		verifyMixDecOfflineAlgorithm = mock(VerifyMixDecOfflineAlgorithm.class);

		final BallotService ballotService = mock(BallotService.class);
		final FactorizeService factorizeService = mock(FactorizeService.class);
		final FactorizedVotesService factorizedVotesService = mock(FactorizedVotesService.class);
		final MixDecOfflineService mixDecOfflineService = mock(MixDecOfflineService.class);
		final VerifyMixDecOfflineService verifyMixDecOfflineService = new VerifyMixDecOfflineService(mixnetInitialPayloadFileRepository,
				mixnetShufflePayloadFileRepository, verifyMixDecOfflineAlgorithm);
		final VotePrimeFactorsFileRepository votePrimeFactorsFileRepository = mock(VotePrimeFactorsFileRepository.class);

		mixFacade = new MixOfflineFacade(ballotBoxService, ballotService, electionEventContextPayloadService, factorizedVotesService,
				factorizeService, mixDecOfflineService, signatureKeystoreSdmTallyService, verifyMixDecOfflineService, votePrimeFactorsFileRepository);

		final ObjectMapper mapper = DomainObjectMapper.getNewInstance();
		final URL electionContextPayloadUrl = MixOfflineFacadeTest.class.getResource(
				"/" + MixOfflineFacadeTest.class.getSimpleName() + "/electionEventContextPayload.json");
		electionEventContextPayload = mapper.readValue(electionContextPayloadUrl, ElectionEventContextPayload.class);

		final Resource initialPayloadsResource = new ClassPathResource(
				"/" + MixOfflineFacadeTest.class.getSimpleName() + "/mixnetInitialPayload.json");
		responseMixnetInitialPayload = mapper.readValue(initialPayloadsResource.getFile(), MixnetInitialPayload.class);

		final Resource shufflePayloadsResource = new ClassPathResource(
				"/" + MixOfflineFacadeTest.class.getSimpleName() + "/mixnetShufflePayloads.json");
		responseMixnetShufflePayloads = mapper.readValue(shufflePayloadsResource.getFile(), new TypeReference<>() {
		});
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
	void mixFacadeThrowsWhenMixingDecryptionNotValid() throws ResourceNotFoundException, SignatureException {
		when(ballotBoxService.getBallotId(ballotBoxId)).thenReturn(ballotId);
		when(ballotBoxService.isDownloaded(ballotBoxId)).thenReturn(true);
		when(electionEventContextPayloadService.load(electionEventId)).thenReturn(electionEventContextPayload);
		when(signatureKeystoreSdmTallyService.verifySignature(any(), any(), any(), any())).thenReturn(true);
		when(mixnetInitialPayloadFileRepository.getPayload(anyString(), anyString(), anyString())).thenReturn(responseMixnetInitialPayload);
		when(mixnetShufflePayloadFileRepository.getPayload(anyString(), anyString(), anyString(), anyInt())).thenReturn(
				responseMixnetShufflePayloads.get(0));
		when(verifyMixDecOfflineAlgorithm.verifyMixDecOffline(any(), any())).thenReturn(false);

		assertThrows(IllegalStateException.class, () -> mixFacade.mixOffline(electionEventId, ballotBoxId));
	}

	private static String genValidUUID() {
		return randomService.genRandomBase16String(UUID_LENGTH).toLowerCase(Locale.ROOT);
	}
}
