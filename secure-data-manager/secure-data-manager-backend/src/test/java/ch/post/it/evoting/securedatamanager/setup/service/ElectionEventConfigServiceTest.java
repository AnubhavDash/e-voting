/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.service;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientKeyPair;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.evotinglibraries.domain.SerializationUtils;
import ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setupvoting.GenSetupEncryptionKeysAlgorithm;
import ch.post.it.evoting.securedatamanager.shared.Constants;
import ch.post.it.evoting.securedatamanager.shared.repository.ElectionEventRepository;
import ch.post.it.evoting.securedatamanager.shared.service.ConfigurationEntityStatusService;
import ch.post.it.evoting.securedatamanager.shared.service.EncryptionParametersPayloadService;
import ch.post.it.evoting.securedatamanager.shared.service.PathResolver;

@DisplayName("An electionEventService")
@ExtendWith(MockitoExtension.class)
class ElectionEventConfigServiceTest {

	private static final Random random = RandomFactory.createRandom();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();
	private static final String ELECTION_EVENT_ID = random.genRandomString(ID_LENGTH, base16Alphabet);

	private static GqGroup gqGroup;
	private static ElGamalMultiRecipientKeyPair keyPair;

	@Mock
	private PathResolver pathResolver;
	@Mock
	private SetupKeyPairService setupKeyPairService;
	@Mock
	private EncryptionParametersPayloadService encryptionParametersPayloadServiceMock;
	@Mock
	private GenSetupEncryptionKeysAlgorithm genSetupEncryptionKeysAlgorithm;
	@Mock
	private ConfigurationEntityStatusService configurationEntityStatusService;
	@Mock
	private ElectionEventDataGeneratorService electionEventDataGeneratorServiceMock;

	private ElectionEventConfigService electionEventConfigService;

	@BeforeEach
	void setUp() {
		electionEventConfigService = new ElectionEventConfigService(pathResolver, setupKeyPairService, mock(ElectionEventRepository.class),
				genSetupEncryptionKeysAlgorithm, configurationEntityStatusService, electionEventDataGeneratorServiceMock,
				encryptionParametersPayloadServiceMock);
	}

	@BeforeAll
	static void setUpAll() {
		gqGroup = SerializationUtils.getGqGroup();
		keyPair = ElGamalMultiRecipientKeyPair.genKeyPair(gqGroup, 1, random);
	}

	@DisplayName("executing create(), with an unsuccessful election event generation, returns an unsuccessful response.")
	@Test
	void createElectionEventGenerateFails() throws IOException {
		when(pathResolver.resolveOfflinePath(anyString())).thenReturn(Paths.get("test"));
		when(encryptionParametersPayloadServiceMock.loadEncryptionGroup(any())).thenReturn(gqGroup);
		when(genSetupEncryptionKeysAlgorithm.genSetupEncryptionKeys(any())).thenReturn(keyPair);

		doNothing().when(setupKeyPairService).save(anyString(), any());

		when(electionEventDataGeneratorServiceMock.generate(anyString())).thenReturn(false);

		assertFalse(electionEventConfigService.create(ELECTION_EVENT_ID));
	}

	@DisplayName("executing create(), with a successful election event generation, returns a successful response and write the related file.")
	@Test
	void create(
			@TempDir
			final Path tempDir) throws IOException {

		final Path offlinePath = tempDir.resolve(Constants.CONFIG_DIR_NAME_OFFLINE);
		Files.createDirectories(offlinePath);
		when(pathResolver.resolveOfflinePath(anyString())).thenReturn(offlinePath);

		when(encryptionParametersPayloadServiceMock.loadEncryptionGroup(any())).thenReturn(gqGroup);
		when(genSetupEncryptionKeysAlgorithm.genSetupEncryptionKeys(any())).thenReturn(keyPair);
		when(configurationEntityStatusService.update(anyString(), anyString(), any())).thenReturn("");

		doNothing().when(setupKeyPairService).save(anyString(), any());

		when(electionEventDataGeneratorServiceMock.generate(anyString())).thenReturn(true);

		assertTrue(electionEventConfigService.create(ELECTION_EVENT_ID));
	}

}
