/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.collectverifierdata;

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
import java.util.List;
import java.util.Objects;

import javax.xml.datatype.XMLGregorianCalendar;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableByteArray;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.hashing.HashFactory;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.xml.XmlNormalizer;
import ch.post.it.evoting.evotinglibraries.xml.hashable.HashableEch0222Factory;
import ch.post.it.evoting.securedatamanager.shared.Constants;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBoxRepository;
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
	private static final BallotBoxRepository ballotBoxRepositoryMock = mock(BallotBoxRepository.class);
	private static final SignatureKeystore<Alias> signatureKeystoreMock = mock(SignatureKeystore.class);
	private static final ElectionEventService electionEventServiceMock = mock(ElectionEventService.class);

	private static Path testFolderPath;
	private static EvotingConfigService evotingConfigService;
	private static TallyComponentDecryptService tallyComponentDecryptService;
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

		record BallotBox(String ballotId, String ballotBoxId) {
		}

		final List<BallotBox> ballotBoxes = List.of(
				new BallotBox("3CF4BD34FA9159F94A0251DE59F84072", "045080AF50A328FAF010AE2C7BD08F02"),
				new BallotBox("4C8F6D239ACA682C7089A3997B7A8684", "B7E6A5D66D85CD7877DC7128C1AD0302"),
				new BallotBox("606915854C9B70E06BAF83D7EE9247ED", "8F65FE8AFC20D39D499DC28ADCAF1D6C"),
				new BallotBox("AA70B01D66FF135539216734E17B4BF3", "3994EC8660A19856E544161C10A3BA81"));

		ballotBoxes.forEach(
				ballotBox -> when(pathResolverMock.resolveBallotBoxPath(ELECTION_EVENT_ID, ballotBox.ballotId, ballotBox.ballotBoxId)).thenReturn(
						testFolderPath.resolve(Constants.BALLOT_BOXES).resolve(ballotBox.ballotBoxId)));

		when(electionEventServiceMock.findElectionEventId()).thenReturn(ELECTION_EVENT_ID);
		evotingConfigService = new EvotingConfigService(electionEventServiceMock,
				new TallyEvotingConfigFileRepository(pathResolverMock, electionEventServiceMock, signatureKeystoreMock));

		tallyComponentDecryptService = new TallyComponentDecryptService(evotingConfigService);

		tallyComponentEch0222Service = new TallyComponentEch0222Service(
				tallyComponentDecryptService,
				evotingConfigService,
				new TallyComponentEch0222FileRepository(pathResolverMock, signatureKeystoreMock, objectMapper, SEED),
				XML_NORMALIZER);

		final TallyComponentVotesService tallyComponentVotesService = new TallyComponentVotesService(
				new TallyComponentVotesFileRepository(pathResolverMock, DomainObjectMapper.getNewInstance()));

		when(ballotBoxRepositoryMock.listByElectionEvent(ELECTION_EVENT_ID)).thenReturn(Files.readString(testFolderPath.resolve("ballotBoxes.json")));

		tallyComponentFilesService = new TallyComponentFilesService(tallyComponentDecryptService, tallyComponentEch0222Service, evotingConfigService,
				ballotBoxRepositoryMock, tallyComponentVotesService);
	}

	@Test
	void happyPath() {
		assertDoesNotThrow(() -> tallyComponentFilesService.generate(ELECTION_EVENT_ID));

		assertTrue(sameEch0222());
	}

	private boolean sameEch0222() {
		final ch.ech.xmlns.ech_0222._1.Delivery eCH0222XML = new TallyComponentEch0222Service(
				tallyComponentDecryptService,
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

}
