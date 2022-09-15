/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkState;

import java.io.File;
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
import ch.post.it.evoting.securedatamanager.HashableContestConfigurationFactory;
import ch.post.it.evoting.securedatamanager.XmlFileRepository;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.evotingconfig.Configuration;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
@ConditionalOnProperty("role.isConfig")
public class ContestConfigurationConfigFileRepository extends XmlFileRepository<Configuration> {
	private static final Logger LOGGER = LoggerFactory.getLogger(ContestConfigurationConfigFileRepository.class);

	private static final String CONTEST_CONFIGURATION_XML = Constants.CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED;
	private static final String CONTEST_CONFIGURATION_XSD = Constants.EVOTIN_CONFIG_XSD;

	private final PathResolver pathResolver;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmConfig;

	public ContestConfigurationConfigFileRepository(final PathResolver pathResolver,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmConfig) {
		this.pathResolver = pathResolver;
		this.signatureKeystoreServiceSdmConfig = signatureKeystoreServiceSdmConfig;
	}

	/**
	 * Loads the contest configuration for the given election event id and validates it against the related XSD. The contest configuration is located
	 * in the {@value CONTEST_CONFIGURATION_XML} file and the related XSD in {@value CONTEST_CONFIGURATION_XSD}.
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

		LOGGER.debug("Loading file {}...", CONTEST_CONFIGURATION_XML);

		final String xmlFilePath = pathResolver.resolveInputPath(electionEventId).resolve(CONTEST_CONFIGURATION_XML).toString();

		if (!new File(xmlFilePath).exists()) {
			LOGGER.warn("The requested {} file does not exist.", xmlFilePath);
			return Optional.empty();
		}

		final String xsdFilePath = pathResolver.resolveSdmConfigPath().resolve(CONTEST_CONFIGURATION_XSD).toString();

		if (!new File(xsdFilePath).exists()) {
			LOGGER.warn("The requested {} file does not exist.", xsdFilePath);
			return Optional.empty();
		}

		final Configuration configuration = read(xmlFilePath, xsdFilePath, Configuration.class);

		checkState(isSignatureValid(configuration, electionEventId));

		LOGGER.debug("File {} successfully loaded.", CONTEST_CONFIGURATION_XML);

		return Optional.of(configuration);
	}

	private boolean isSignatureValid(final Configuration configuration, final String electionEventId) {
		final byte[] signature = configuration.getSignature();
		final Hashable hashable = HashableContestConfigurationFactory.fromConfiguration(configuration);
		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentConfig(electionEventId);
		try {
			// TODO: Temporary the signature is verified only if present.
			return signature == null || signatureKeystoreServiceSdmConfig.verifySignature(Alias.SDM_CONFIG, hashable, additionalContextData,
					signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Unable to verify contest configuration signature. [electionEventId: %s]", electionEventId), e);
		}
	}

}
