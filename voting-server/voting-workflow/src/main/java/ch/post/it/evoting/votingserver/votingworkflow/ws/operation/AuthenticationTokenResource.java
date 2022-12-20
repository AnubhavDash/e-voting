/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.ws.operation;

import java.io.IOException;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.json.JsonObject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import ch.post.it.evoting.votingserver.commons.beans.challenge.CredentialInformation;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationExceptionMessages;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.EntryPersistenceException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.SemanticErrorException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.SyntaxErrorException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.util.ValidationUtils;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication.AuthenticationTokenService;

import jakarta.validation.constraints.NotNull;

/**
 * The end point for the Authentication Tokens.
 */
@Path("/tokens")
@Stateless(name = "vw-AuthenticationTokenResource")
public class AuthenticationTokenResource {

	// The name of the parameter value tenant id.
	private static final String PARAMETER_VALUE_TENANT_ID = "tenantId";

	// The name of the parameter value election event id.
	private static final String PARAMETER_VALUE_ELECTION_EVENT_ID = "electionEventId";

	// Tracking id used for logging and tracking purposes
	@Inject
	private TrackIdInstance trackIdInstance;

	@Inject
	private AuthenticationTokenService authenticationTokenService;

	/**
	 * Gets the authentication token which matches with the given parameters.
	 *
	 * @param tenantId              - the tenant identifier.
	 * @param electionEventId       - the election event identifier.
	 * @param credentialInformation - the credential information.
	 * @param request               - the http servlet request.
	 * @return if the operation is successfully performed, the associated authentication token
	 * @throws ApplicationException      if parameter validation fails
	 * @throws ResourceNotFoundException if the voter information is not found
	 * @throws DuplicateEntryException   if the unique constraint is violated.
	 * @throws EntryPersistenceException if fails trying to update an entity.
	 */
	@POST
	@Path("/tenant/{tenantId}/electionevent/{electionEventId}")
	@Produces(MediaType.APPLICATION_JSON)
	@Consumes(MediaType.APPLICATION_JSON)
	public Response getAuthenticationInformation(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(PARAMETER_VALUE_TENANT_ID)
			final String tenantId,
			@PathParam(PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@NotNull
			final CredentialInformation credentialInformation,
			@Context
			final HttpServletRequest request)
			throws ApplicationException, ResourceNotFoundException, IOException, DuplicateEntryException, EntryPersistenceException,
			SemanticErrorException, SyntaxErrorException {

		trackIdInstance.setTrackId(trackingId);

		// validate input credentialInformation for syntax or semantic errors
		ValidationUtils.validate(credentialInformation);

		final String credentialId = credentialInformation.getCredentialId();
		validateInput(tenantId, electionEventId, credentialId);

		// generates the authentication token message with auth token and
		// validation error
		final JsonObject authTokenMessage = authenticationTokenService.getAuthenticationToken(tenantId, electionEventId, credentialInformation);

		// Returns authentication token
		return Response.ok().entity(authTokenMessage.toString()).build();
	}

	// Does a basic validation of the input. In case something is wrong, just
	// throws an exception.
	private void validateInput(final String tenantId, final String electionEventId, final String credentialId) throws ApplicationException {
		if (tenantId == null || "".equals(tenantId)) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_TENANT_ID_IS_NULL);
		}
		if (electionEventId == null || "".equals(electionEventId)) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_ELECTION_EVENT_ID_IS_NULL);
		}
		if (credentialId == null || "".equals(credentialId)) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_CREDENTIAL_ID_IS_NULL);
		}
	}
}
