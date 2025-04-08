/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.collectdataverifier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SignatureException;
import java.util.Arrays;
import java.util.Objects;

import javax.xml.datatype.XMLGregorianCalendar;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableByteArray;
import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.hashing.HashFactory;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.protocol.algorithms.preliminaries.channelsecurity.XMLSignatureService;
import ch.post.it.evoting.evotinglibraries.xml.XmlNormalizer;
import ch.post.it.evoting.evotinglibraries.xml.hashable.HashableEch0222Factory;
import ch.post.it.evoting.securedatamanager.shared.Constants;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBox;
import ch.post.it.evoting.securedatamanager.shared.KeystoreRepository;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBoxService;
import ch.post.it.evoting.securedatamanager.shared.process.ElectionEventService;
import ch.post.it.evoting.securedatamanager.shared.process.EvotingConfigService;
import ch.post.it.evoting.securedatamanager.tally.process.TallyComponentVotesFileRepository;
import ch.post.it.evoting.securedatamanager.tally.process.TallyComponentVotesService;
import ch.post.it.evoting.securedatamanager.tally.process.TallyPathResolver;

@ExtendWith(MockitoExtension.class)
class TallyComponentFilesServiceTest {

	private static final String ELECTION_EVENT_ID = "39A1DF13C014F49C41886A9A26194CD5";
	private static final String SEED = "NE_20231124_TT05";
	private static final XmlNormalizer XML_NORMALIZER = new XmlNormalizer();
	private static final Hash hash = HashFactory.createHash();
	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();

	private static final TallyPathResolver pathResolverMock = mock(TallyPathResolver.class);
	private static final BallotBoxService ballotBoxServiceMock = mock(BallotBoxService.class);
	private static final SignatureKeystore<Alias> signatureKeystoreMock = mock(SignatureKeystore.class);
	private static final ElectionEventService electionEventServiceMock = mock(ElectionEventService.class);

	private static KeystoreRepository keystoreRepository;
	private static Path testFolderPath;
	private static EvotingConfigService evotingConfigService;
	private static TallyComponentEch0222Service tallyComponentEch0222Service;
	private static TallyComponentFilesService tallyComponentFilesService;

	@BeforeAll
	static void setUpAll(
			@TempDir
			final Path tempDir) throws SignatureException, URISyntaxException, IOException {

		when(signatureKeystoreMock.generateSignature(any(), any())).thenReturn(new ImmutableByteArray("signature".getBytes(StandardCharsets.UTF_8)));
		when(signatureKeystoreMock.verifySignature(any(), any(), any(), any())).thenReturn(true);

		testFolderPath = Paths.get(
				Objects.requireNonNull(TallyComponentFilesServiceTest.class.getResource("/TallyComponentFilesServiceTest/")).toURI());

		when(pathResolverMock.resolveConfigurationPath()).thenReturn(testFolderPath);
		when(pathResolverMock.resolveElectionEventPath(ELECTION_EVENT_ID)).thenReturn(tempDir);

		final ImmutableList<String> ballotBoxIds = ImmutableList.of(
				"F0137CD4C57A206EA0A175B37DF28B3C",
				"618D3E70747E2FFDB67EC7AA8468F44F",
				"51002979E44352ACA2B64229581215F0",
				"BF4A4C46B0E4AC5840A43320639CD2C1");

		ballotBoxIds.forEach(
				ballotBox -> when(pathResolverMock.resolveBallotBoxPath(ELECTION_EVENT_ID, ballotBox)).thenReturn(
						testFolderPath.resolve(Constants.BALLOT_BOXES).resolve(ballotBox)));

		final XMLSignatureService xmlSignatureService = new XMLSignatureService();
		final Path keyStorePasswordPath = testFolderPath.resolve("local_direct_trust_pw_sdm_tally.txt");
		final Path keyStorePath = testFolderPath.resolve("local_direct_trust_keystore_sdm_tally.p12");
		keystoreRepository = new KeystoreRepository(keyStorePath, keyStorePasswordPath, Alias.SDM_TALLY, "direct_trust_keystore_sdm_", "direct_trust_pw_sdm_");

		when(electionEventServiceMock.findElectionEventId()).thenReturn(ELECTION_EVENT_ID);
		evotingConfigService = new EvotingConfigService(electionEventServiceMock,
				new TallyEvotingConfigFileRepository(pathResolverMock, electionEventServiceMock, keystoreRepository, xmlSignatureService));

		tallyComponentEch0222Service = new TallyComponentEch0222Service(
				evotingConfigService,
				new TallyComponentEch0222FileRepository(pathResolverMock, signatureKeystoreMock, objectMapper, SEED),
				XML_NORMALIZER);

		final TallyComponentVotesService tallyComponentVotesService = new TallyComponentVotesService(
				new TallyComponentVotesFileRepository(pathResolverMock, DomainObjectMapper.getNewInstance()));

		when(ballotBoxServiceMock.getBallotBoxes(ELECTION_EVENT_ID)).thenReturn(getBallotBoxes());

		tallyComponentFilesService = new TallyComponentFilesService(ballotBoxServiceMock, evotingConfigService, tallyComponentVotesService,
				tallyComponentEch0222Service);
	}

	@Test
	void happyPath() {

		assertDoesNotThrow(() -> tallyComponentFilesService.generate(ELECTION_EVENT_ID));

		assertTrue(sameEch0222());
	}

	private boolean sameEch0222() {
		final ch.ech.xmlns.ech_0222._1.Delivery eCH0222XML = new TallyComponentEch0222Service(
				evotingConfigService,
				new TallyComponentEch0222FileRepository(pathResolverMock, signatureKeystoreMock, objectMapper, SEED),
				XML_NORMALIZER)
				.load(ELECTION_EVENT_ID);

		final ch.ech.xmlns.ech_0222._1.Delivery regenerated = tallyComponentEch0222Service.load(ELECTION_EVENT_ID);

		// Ignore timestamp fields (use original timestamps in re-generated file).
		final XMLGregorianCalendar eCH0222OriginalMessageDate = eCH0222XML.getDeliveryHeader().getMessageDate();
		regenerated.getDeliveryHeader().withMessageDate(eCH0222OriginalMessageDate);
		final XMLGregorianCalendar eCH0222OriginalCreationDateTime = eCH0222XML.getRawDataDelivery().getReportingBody().getCreationDateTime();
		regenerated.getRawDataDelivery().getReportingBody().withCreationDateTime(eCH0222OriginalCreationDateTime);

		final Hashable hashableECH0222XML = HashableEch0222Factory.fromDelivery(eCH0222XML);
		final Hashable hashableECH0222XMLRegenerated = HashableEch0222Factory.fromDelivery(regenerated);

		return Objects.equals(hash.recursiveHash(hashableECH0222XML), hash.recursiveHash(hashableECH0222XMLRegenerated));
	}

	private static ImmutableList<BallotBox> getBallotBoxes() throws IOException {
		final String bb = Files.readString(testFolderPath.resolve("ballotBoxes.json"));
		final BallotBox[] ballotBoxes = objectMapper.readValue(bb, BallotBox[].class);
		return ImmutableList.from(Arrays.asList(ballotBoxes));

	}
}
