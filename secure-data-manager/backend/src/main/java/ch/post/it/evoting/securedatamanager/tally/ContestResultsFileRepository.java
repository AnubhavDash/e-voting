/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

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
import ch.post.it.evoting.securedatamanager.XmlFileRepository;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.Results;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
@ConditionalOnProperty("role.isTally")
public class ContestResultsFileRepository extends XmlFileRepository<Results> {
	private static final Logger LOGGER = LoggerFactory.getLogger(ContestResultsFileRepository.class);

	private static final String CONTEST_RESULTS_XML = Constants.EVOTING_DECRYPT_XML;
	private static final String CONTEST_RESULTS_XSD = Constants.EVOTING_DECRYPT_XSD;

	private final PathResolver pathResolver;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally;

	public ContestResultsFileRepository(final PathResolver pathResolver,
			@Qualifier("keystoreServiceSdmTally")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmTally) {
		this.pathResolver = pathResolver;
		this.signatureKeystoreServiceSdmTally = signatureKeystoreServiceSdmTally;
	}

	/**
	 * Saves the given results in the {@value CONTEST_RESULTS_XML} file while validating it against the related {@value CONTEST_RESULTS_XSD}.
	 *
	 * @param results         the results. Must be non-null.
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @throws NullPointerException      if any input is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public void save(final Results results, final String electionEventId) {

		checkNotNull(results);
		validateUUID(electionEventId);

		LOGGER.debug("Signing contest results... [electionEventId: {}]", electionEventId);

		final byte[] signature = getSignature(results, electionEventId);
		results.setSignature(signature);

		LOGGER.debug("Contest results successfully signed. [electionEventId: {}]", electionEventId);

		LOGGER.debug("Saving file {}... [electionEventId: {}]", CONTEST_RESULTS_XML, electionEventId);

		final String xsdFilePath = pathResolver.resolveSdmConfigPath().resolve(CONTEST_RESULTS_XSD).toString();
		final String extendedFilename = String.format(CONTEST_RESULTS_XML, results.getContestIdentification());
		final String xmlFilePath = pathResolver.resolveOutputPath(electionEventId).resolve(extendedFilename).toString();

		write(results, xsdFilePath, xmlFilePath);

		LOGGER.debug("File {} successfully saved. [electionEventId: {}]", CONTEST_RESULTS_XML, electionEventId);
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
