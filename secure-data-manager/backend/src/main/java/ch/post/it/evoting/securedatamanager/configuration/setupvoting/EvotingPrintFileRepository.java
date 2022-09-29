/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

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
import ch.post.it.evoting.domain.hashable.HashableVotingCardListFactory;
import ch.post.it.evoting.domain.xmlns.evotingprint.VotingCardList;
import ch.post.it.evoting.securedatamanager.XmlFileRepository;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
@ConditionalOnProperty("role.isConfig")
public class EvotingPrintFileRepository extends XmlFileRepository<VotingCardList> {
	private static final Logger LOGGER = LoggerFactory.getLogger(EvotingPrintFileRepository.class);

	private static final String VOTING_CARD_LIST_XML = Constants.EVOTING_PRINT_XML;

	private final PathResolver pathResolver;
	private final SignatureKeystore<Alias> signatureKeystoreServiceSdmConfig;

	public EvotingPrintFileRepository(
			final PathResolver pathResolver,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystore<Alias> signatureKeystoreServiceSdmConfig) {
		this.pathResolver = pathResolver;
		this.signatureKeystoreServiceSdmConfig = signatureKeystoreServiceSdmConfig;
	}

	/**
	 * Saves the given voting card list in the {@value VOTING_CARD_LIST_XML} file while validating it against the related
	 * {@value XsdConstants#EVOTING_PRINT_XSD}.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @param votingCardList  the voting card list. Must be non-null.
	 * @throws NullPointerException      if any input is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public void save(final String electionEventId, final VotingCardList votingCardList) {
		validateUUID(electionEventId);
		checkNotNull(votingCardList);

		LOGGER.debug("Signing evoting-print... [electionEventId: {}]", electionEventId);

		final byte[] signature = getSignature(votingCardList, electionEventId);
		votingCardList.setSignature(signature);

		LOGGER.debug("Evoting-print successfully signed. [electionEventId: {}]", electionEventId);

		LOGGER.debug("Saving file {}... [electionEventId: {}]", VOTING_CARD_LIST_XML, electionEventId);

		final String extendedFilename = String.format(VOTING_CARD_LIST_XML, votingCardList.getContest().getContestIdentification());
		final Path xmlFilePath = pathResolver.resolvePrintingPath(electionEventId).resolve(extendedFilename);

		final URI schemaUri;
		try {
			schemaUri = this.getClass().getResource(XsdConstants.EVOTING_PRINT_XSD).toURI();
		} catch (final URISyntaxException e) {
			throw new IllegalStateException(String.format("Failed to load the xsd schema. [schema: %s]", XsdConstants.EVOTING_PRINT_XSD), e);
		}

		final Path writePath = write(votingCardList, Paths.get(schemaUri), xmlFilePath);

		LOGGER.debug("File successfully saved. [electionEventId: {}, path: {}]", electionEventId, writePath);
	}

	private byte[] getSignature(final VotingCardList votingCardList, final String electionEventId) {
		final Hashable hashable = HashableVotingCardListFactory.fromVotingCardList(votingCardList);
		final Hashable additionalContextData = ChannelSecurityContextData.tallyComponentDecrypt(electionEventId);

		try {
			return signatureKeystoreServiceSdmConfig.generateSignature(hashable, additionalContextData);
		} catch (final SignatureException e) {
			throw new IllegalStateException(String.format("Could not sign voting card list. [electionEventId: %s]", electionEventId));
		}
	}

}
