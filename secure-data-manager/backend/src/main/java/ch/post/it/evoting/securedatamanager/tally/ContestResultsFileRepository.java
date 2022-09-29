/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SignatureException;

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
import ch.post.it.evoting.domain.hashable.HashableConstestResultsFactory;
import ch.post.it.evoting.domain.xmlns.evotingdecrypt.Results;
import ch.post.it.evoting.securedatamanager.XmlFileRepository;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
@ConditionalOnProperty("role.isTally")
public class ContestResultsFileRepository extends XmlFileRepository<Results> {
	private static final Logger LOGGER = LoggerFactory.getLogger(ContestResultsFileRepository.class);

	private static final String CONTEST_RESULTS_XML = Constants.EVOTING_DECRYPT_XML;

	private final PathResolver pathResolver;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally;

	public ContestResultsFileRepository(final PathResolver pathResolver,
			@Qualifier("keystoreServiceSdmTally")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally) {
		this.pathResolver = pathResolver;
		this.signatureKeystoreServiceSdmTally = signatureKeystoreServiceSdmTally;
	}

	/**
	 * Saves the given results in the {@value CONTEST_RESULTS_XML} file while validating it against the related
	 * {@value XsdConstants#EVOTING_DECRYPT_XSD}.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @param results         the results. Must be non-null.
	 * @throws NullPointerException      if any input is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public void save(final String electionEventId, final Results results) {
		validateUUID(electionEventId);
		checkNotNull(results);

		LOGGER.debug("Signing contest results... [electionEventId: {}]", electionEventId);

		final byte[] signature = getSignature(results, electionEventId);
		results.setSignature(signature);

		LOGGER.debug("Contest results successfully signed. [electionEventId: {}]", electionEventId);

		LOGGER.debug("Saving file {}... [electionEventId: {}]", CONTEST_RESULTS_XML, electionEventId);

		final String extendedFilename = String.format(CONTEST_RESULTS_XML, results.getContestIdentification());
		final Path xmlFilePath = pathResolver.resolveOutputPath(electionEventId).resolve(extendedFilename);

		final URI schemaUri;
		try {
			schemaUri = this.getClass().getResource(XsdConstants.EVOTING_DECRYPT_XSD).toURI();
		} catch (final URISyntaxException e) {
			throw new IllegalStateException(String.format("Failed to load the xsd schema. [electionEventId: %s, schema: %s]", electionEventId,
					XsdConstants.EVOTING_DECRYPT_XSD), e);
		}

		final Path writePath = write(results, Paths.get(schemaUri), xmlFilePath);

		LOGGER.debug("File successfully saved. [electionEventId: {}, path: {}]", electionEventId, writePath);
	}

	private byte[] getSignature(final Results results, final String electionEventId) {
		final Hashable hashable = HashableConstestResultsFactory.fromResults(results);
		final Hashable additionalContextData = ChannelSecurityContextData.tallyComponentDecrypt(electionEventId);

		try {
			return signatureKeystoreServiceSdmTally.generateSignature(hashable, additionalContextData);
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Could not sign contest results. [electionEventId: %s]", electionEventId));
		}
	}

}
