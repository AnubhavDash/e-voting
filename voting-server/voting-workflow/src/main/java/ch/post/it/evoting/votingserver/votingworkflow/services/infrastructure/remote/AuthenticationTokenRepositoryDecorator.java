/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import java.io.IOException;

import javax.decorator.Decorator;
import javax.decorator.Delegate;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.domain.election.validation.ValidationResult;
import ch.post.it.evoting.votingserver.commons.beans.challenge.CredentialInformation;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication.AuthenticationTokenMessage;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication.AuthenticationTokenRepository;

/**
 * Decorator of the authentication token repository.
 */
@Decorator
public class AuthenticationTokenRepositoryDecorator implements AuthenticationTokenRepository {

	private static final Logger LOGGER = LoggerFactory.getLogger(AuthenticationTokenRepositoryDecorator.class);

	@Inject
	@Delegate
	private AuthenticationTokenRepository authenticationTokenRepository;

	/**
	 * @see AuthenticationTokenRepository#getAuthenticationToken(String, String, CredentialInformation)
	 */
	@Override
	public AuthenticationTokenMessage getAuthenticationToken(String tenantId, String electionEventId, CredentialInformation credentialInformation)
			throws ResourceNotFoundException, ApplicationException {
		LOGGER.info("Getting authentication token. [tenantId: {}, electionEventId: {}]", tenantId, electionEventId);

		try {
			AuthenticationTokenMessage authenticationToken = authenticationTokenRepository.getAuthenticationToken(tenantId, electionEventId,
					credentialInformation);
			LOGGER.info("AuthenticationToken has been properly generated. [tenantId: {}, electionEventId: {}, generated: {}]",
					tenantId, electionEventId, authenticationToken.getAuthenticationToken() != null);

			return authenticationToken;

		} catch (RetrofitException e) {
			logTokenNotFoundError(tenantId, electionEventId);
			if (e.getHttpCode() == 404) {
				throw new ResourceNotFoundException(e.getMessage());
			} else {
				throw new ApplicationException(e.getMessage());
			}
		} catch (ResourceNotFoundException e) {
			logTokenNotFoundError(tenantId, electionEventId);
			throw e;
		}
	}

	/**
	 * @see AuthenticationTokenRepository#validateAuthenticationToken(String, String, String, String)
	 */
	@Override
	public ValidationResult validateAuthenticationToken(String tenantId, String electionEventId, String votingCardId, String authenticationToken)
			throws IOException, ResourceNotFoundException, ApplicationException {
		LOGGER.info("Validating authentication token. [tenantId: {}, electionEventId: {}, votingCardId: {}]", tenantId, electionEventId,
				votingCardId);

		try {

			return authenticationTokenRepository.validateAuthenticationToken(tenantId, electionEventId, votingCardId, authenticationToken);

		} catch (RetrofitException e) {
			logTokenNotFoundError(tenantId, electionEventId);
			if (e.getHttpCode() == 404) {
				throw new ResourceNotFoundException(e.getMessage());
			} else {
				throw new ApplicationException(e.getMessage());
			}
		} catch (ResourceNotFoundException e) {
			logTokenNotFoundError(tenantId, electionEventId);
			throw e;
		}
	}

	private void logTokenNotFoundError(String tenant, String electionEvent) {
		LOGGER.error("Voter information not found. [tenantId: {}, electionEventId: {}]", tenant, electionEvent);
	}
}
