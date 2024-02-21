/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.directtrusttool.backend.process;

import static ch.post.it.evoting.directtrusttool.backend.model.ComponentStorageRepository.Type.KEYSTORE;
import static ch.post.it.evoting.directtrusttool.backend.model.ComponentStorageRepository.Type.PASSWORD;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static java.lang.String.format;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.signing.AuthorityInformation;
import ch.post.it.evoting.directtrusttool.backend.model.ComponentStorageRepository;
import ch.post.it.evoting.directtrusttool.backend.web.dto.KeyStoreProperties;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

@Service
public class KeyStoreService {
	private static final String KEYSTORE_PREFIX = "signing_keystore";
	private static final String KEYSTORE_EXTENSION = "p12";
	private static final String PASSWORD_PREFIX = "signing_pw";
	private static final String PASSWORD_EXTENSION = "txt";
	private final ComponentStorageRepository componentStorageRepository;
	private final SessionService sessionService;
	private final PemConverterService pemConverterService;

	public KeyStoreService(final ComponentStorageRepository componentStorageRepository, final SessionService sessionService,
			final PemConverterService pemConverterService) {
		this.componentStorageRepository = componentStorageRepository;
		this.sessionService = sessionService;
		this.pemConverterService = pemConverterService;
	}

	public void generateKeyStores(final String sessionId, final KeyStoreProperties properties) {
		validateUUID(sessionId);
		checkNotNull(properties);
		checkState(sessionService.getSessionPhase(sessionId).equals(Phase.GENERATE_KEYSTORE));

		componentStorageRepository.createNewStorage(sessionId, properties.wantedComponents());

		final KeystoreCreator keystoreCreator = new KeystoreCreator(properties.validUntil(),
				AuthorityInformation.builder()
						.setCommonName("") // the name will be overwritten with component name
						.setCountry(properties.country())
						.setState(properties.state())
						.setLocality(properties.locality())
						.setOrganisation(properties.organisation())
						.build());

		componentStorageRepository.selectedComponents(sessionId).forEach(component -> {
			final KeystoreCreator.Output output = keystoreCreator.generateKeyStore(component);
			componentStorageRepository.putString(
					new ComponentStorageRepository.Key(sessionId, component, PASSWORD), output.password());
			componentStorageRepository.putBytes(new ComponentStorageRepository.Key(sessionId, component, KEYSTORE),
					output.keyStore());
			Optional.ofNullable(output.publicKey())
					.ifPresent(bytes -> componentStorageRepository.putBytes(
							new ComponentStorageRepository.Key(sessionId, component, ComponentStorageRepository.Type.PUBLIC_KEY),
							pemConverterService.toPem(bytes).getBytes(StandardCharsets.UTF_8)));
		});

		sessionService.setPhase(sessionId, Phase.SHARING_PUBLIC_KEYS);
	}

	public byte[] downloadKeyStores(final String sessionId, final String userCustomSuffix) {
		validateUUID(sessionId);
		checkState(sessionService.getSessionPhase(sessionId).equals(Phase.DOWNLOAD_KEYSTORE));
		checkNotNull(userCustomSuffix);
		checkState(userCustomSuffix.matches("[a-zA-Z0-9]*"));

		final Map<String, byte[]> filesMap = componentStorageRepository.selectedComponents(sessionId).stream()
				.flatMap(component -> Stream.of(
						createDownloableEntry(sessionId, KEYSTORE_PREFIX, component, userCustomSuffix, KEYSTORE_EXTENSION, KEYSTORE),
						createDownloableEntry(sessionId, PASSWORD_PREFIX, component, userCustomSuffix, PASSWORD_EXTENSION, PASSWORD)))
				.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
		return Zipper.zip(filesMap);
	}

	public Set<Alias> getKeystoreNames(final String sessionId) {
		return componentStorageRepository.selectedComponents(sessionId);
	}

	private Map.Entry<String, byte[]> createDownloableEntry(final String sessionId, final String prefix, final Alias component,
			final String customSuffix,
			final String extension, final ComponentStorageRepository.Type type) {
		final byte[] data = componentStorageRepository.getBytes(new ComponentStorageRepository.Key(sessionId, component, type)).orElseThrow();
		final String name = format("%s_%s_%s.%s", prefix, component.get(), customSuffix, extension).replaceAll("_(?=\\.)", "");
		return Map.entry(name, data);
	}
}
