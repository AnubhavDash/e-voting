/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.ws.operation;

import java.io.IOException;

import javax.ejb.Stateless;
import javax.inject.Inject;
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

import org.slf4j.Logger;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.domain.election.model.vote.Vote;
import ch.post.it.evoting.domain.election.validation.ValidationError;
import ch.post.it.evoting.domain.election.validation.ValidationErrorType;
import ch.post.it.evoting.domain.election.validation.ValidationException;
import ch.post.it.evoting.domain.election.validation.ValidationResult;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.util.ValidationUtils;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication.AuthenticationToken;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication.AuthenticationTokenService;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.vote.ValidationVoteResult;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.service.VoteService;

import jakarta.validation.constraints.NotNull;

/**
 * Web service which will handle the process of voting and storing a ballot. For now this class is implemented only for testing purposes.
 */
@Path("/votes")
@Stateless(name = "vw-VoteResource")
public class VoteResource {

	private static final String PARAMETER_VALUE_TENANT_ID = "tenantId";

	private static final String PARAMETER_VALUE_VOTING_CARD_ID = "votingCardId";

	private static final String PARAMETER_VALUE_ELECTION_EVENT_ID = "electionEventId";

	private static final String PARAMETER_AUTHENTICATION_TOKEN = "authenticationToken";

	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();

	@Inject
	private AuthenticationTokenService authenticationTokenService;

	@Inject
	private VoteService voteService;

	@Inject
	private Logger logger;

	@Inject
	private TrackIdInstance trackIdInstance;

	/**
	 * Receives a vote in json as parameter, tries to validate and store a vote.
	 *
	 * @param tenantId                      - the tenant identifier.
	 * @param electionEventId               - the election event identifier.
	 * @param votingCardId                  - the voting card identifier.
	 * @param authenticationTokenJsonString - the authentication token in json format received in the header.
	 * @param voteJsonString                The vote json input with all the necessary information.
	 * @param request                       - the http servlet request.
	 * @return Returns an HTTP 200 response if OK, and error code otherwise.
	 * @throws ApplicationException      if there are validation errors in input parameters.
	 * @throws IOException               if there are problems during convention to json format.
	 * @throws ResourceNotFoundException if ballot if not found.
	 * @throws DuplicateEntryException   if the voting card state can not be correctly saved.
	 */
	@Path("/tenant/{tenantId}/electionevent/{electionEventId}/votingcard/{votingCardId}")
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response validateVoteAndStore(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
					String trackingId,
			@PathParam(PARAMETER_VALUE_TENANT_ID)
					String tenantId,
			@PathParam(PARAMETER_VALUE_ELECTION_EVENT_ID)
					String electionEventId,
			@PathParam(PARAMETER_VALUE_VOTING_CARD_ID)
					String votingCardId,
			@NotNull
			@HeaderParam(PARAMETER_AUTHENTICATION_TOKEN)
					String authenticationTokenJsonString,
			@NotNull
					String voteJsonString,
			@Context
					HttpServletRequest request) throws ApplicationException, IOException, ResourceNotFoundException, DuplicateEntryException {

		// set the track id to be logged
		trackIdInstance.setTrackId(trackingId);

		validateInput(tenantId, electionEventId, votingCardId);

		AuthenticationToken authenticationToken;
		ValidationResult authTokenValidationResult;
		try {
			// convert from json to object
			authenticationToken = objectMapper.readValue(authenticationTokenJsonString, AuthenticationToken.class);

			// validate auth token
			ValidationUtils.validate(authenticationToken);
			// returns the result of authentication token validation
			authTokenValidationResult = authenticationTokenService
					.validateAuthenticationToken(tenantId, electionEventId, votingCardId, authenticationTokenJsonString);
		} catch (IOException | IllegalArgumentException | ValidationException e) {
			final String error = "Invalid authentication token format.";
			logger.error(error, e);

			ValidationResult validationResult = new ValidationResult(false);
			ValidationError validationError = new ValidationError(ValidationErrorType.FAILED);
			validationError.setErrorArgs(new String[] { error });
			validationResult.setValidationError(validationError);
			return Response.status(Response.Status.UNAUTHORIZED).entity(validationResult).build();
		}

		// no need to continue if auth token is invalid
		if (!authTokenValidationResult.isResult()) {
			return getResponseInvalidToken(authTokenValidationResult);
		}

		// we have validated the authentication token, so let's proceed with
		// validating the Vote

		Vote vote;
		try {
			// validate vote
			vote = obtainVote(authenticationTokenJsonString, voteJsonString);
			vote.setTenantId(authenticationToken.getVoterInformation().getTenantId());
			vote.setElectionEventId(authenticationToken.getVoterInformation().getElectionEventId());
			vote.setVotingCardId(votingCardId);
			vote.setBallotBoxId(authenticationToken.getVoterInformation().getBallotBoxId());
			vote.setBallotId(authenticationToken.getVoterInformation().getBallotId());
			// token signature used to validate the signature of vote
			vote.setAuthenticationTokenSignature(authenticationToken.getSignature());
			vote.setVerificationCardId(authenticationToken.getVoterInformation().getVerificationCardId());
			vote.setVerificationCardSetId(authenticationToken.getVoterInformation().getVerificationCardSetId());
			ValidationUtils.validate(vote);
		} catch (ValidationException | IOException e) {
			logger.error("Invalid vote format.", e);
			return Response.status(Response.Status.BAD_REQUEST).build();
		}

		ValidationVoteResult validationVoteResult = voteService
				.validateVoteAndStore(tenantId, electionEventId, votingCardId, authenticationToken.getVoterInformation().getVerificationCardId(),
						vote, authenticationTokenJsonString);

		return Response.ok().entity(objectMapper.writeValueAsString(validationVoteResult)).build();

	}

	/**
	 * Obtain vote.
	 *
	 * @param authenticationTokenJsonString the authentication token json string
	 * @param voteJsonString                the vote json string
	 * @return the vote
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	private Vote obtainVote(String authenticationTokenJsonString, String voteJsonString) throws IOException {
		Vote vote = objectMapper.readValue(voteJsonString, Vote.class);
		vote.setAuthenticationToken(authenticationTokenJsonString);
		return vote;
	}

	/**
	 * Validate input.
	 *
	 * @param tenantId        the tenant id
	 * @param electionEventId the election event id
	 * @param votingCardId    the voting card id
	 * @throws ApplicationException the application exception
	 */
	// throws an exception.
	private void validateInput(String tenantId, String electionEventId, String votingCardId) throws ApplicationException {
		if (tenantId == null || "".equals(tenantId)) {
			throw new ApplicationException("Invalid parameter: tenantId cannot be null or empty");
		}
		if (electionEventId == null || "".equals(electionEventId)) {
			throw new ApplicationException("Invalid parameter: electionEventId cannot be null or empty");
		}
		if (votingCardId == null || "".equals(votingCardId)) {
			throw new ApplicationException("Invalid parameter: votingCardId cannot be null or empty");
		}
	}

	/**
	 * Constructs the response given a invalid validation result.
	 *
	 * @param validationResult the invalid validation result.
	 * @return a response with the status UNAUTHORIZED.
	 */
	private Response getResponseInvalidToken(ValidationResult validationResult) throws ApplicationException {
		try {
			String json = objectMapper.writeValueAsString(validationResult);
			return Response.status(Response.Status.UNAUTHORIZED).entity(json).build();
		} catch (IOException e) {
			throw new ApplicationException("Failed to convert object to json format.", e);
		}
	}
}
