/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkState;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SignatureException;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.XsdConstants;
import ch.post.it.evoting.domain.hashable.HashableContestConfigurationFactory;
import ch.post.it.evoting.domain.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.securedatamanager.XmlFileRepository;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
@ConditionalOnProperty("role.isTally")
public class ContestConfigurationTallyFileRepository extends XmlFileRepository<Configuration> {
	private static final Logger LOGGER = LoggerFactory.getLogger(ContestConfigurationTallyFileRepository.class);

	private static final String CONTEST_CONFIGURATION_XML = Constants.CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED;

	private final PathResolver pathResolver;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally;

	public ContestConfigurationTallyFileRepository(final PathResolver pathResolver,
			@Qualifier("keystoreServiceSdmTally")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally) {
		this.pathResolver = pathResolver;
		this.signatureKeystoreServiceSdmTally = signatureKeystoreServiceSdmTally;
	}

	/**
	 * Loads the contest configuration for the given election event id and validates it against the related XSD. The contest configuration is located
	 * in the {@value CONTEST_CONFIGURATION_XML} file and the related XSD in {@value XsdConstants#EVOTING_CONFIG_XSD}.
	 * <p>
	 * If the contest configuration file or the related XSD does not exist this method returns an empty Optional.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @return the contest configuration as an {@link Optional}.
	 * @throws NullPointerException      if the election event id is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public Optional<Configuration> load(final String electionEventId) {

		validateUUID(electionEventId);

		LOGGER.debug("Loading configuration anonymized file. [electionEventId: {}]", electionEventId);

		final Path xmlFilePath = pathResolver.resolveInputPath(electionEventId).resolve(CONTEST_CONFIGURATION_XML);

		if (!Files.exists(xmlFilePath)) {
			LOGGER.debug("The requested file does not exist. [electionEventId: {}, xmlFilePath: {}]", electionEventId, xmlFilePath);
			return Optional.empty();
		}

		final URI schemaUri;
		try {
			schemaUri = this.getClass().getResource(XsdConstants.EVOTING_CONFIG_XSD).toURI();
		} catch (final URISyntaxException e) {
			throw new IllegalStateException(String.format("Failed to load the xsd schema. [electionEventId: %s, schema: %s]", electionEventId,
					XsdConstants.EVOTING_CONFIG_XSD), e);
		}
		final Configuration configuration = read(xmlFilePath, Paths.get(schemaUri), Configuration.class);

		checkState(isSignatureValid(configuration, electionEventId));

		LOGGER.debug("File successfully loaded. [electionEventId: {}, file: {}]", electionEventId, CONTEST_CONFIGURATION_XML);

		return Optional.of(configuration);
	}

	private boolean isSignatureValid(final Configuration configuration, final String electionEventId) {
		final byte[] signature = configuration.getSignature();
		final Hashable hashable = HashableContestConfigurationFactory.fromConfiguration(configuration);
		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentConfig();
		try {
			return signatureKeystoreServiceSdmTally.verifySignature(Alias.SDM_CONFIG, hashable, additionalContextData, signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Unable to verify contest configuration signature. [electionEventId: %s]", electionEventId),
					e);
		}
	}

}
