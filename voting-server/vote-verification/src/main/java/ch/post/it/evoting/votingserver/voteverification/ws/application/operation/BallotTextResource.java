/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.ws.application.operation;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.GET;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.voteverification.service.BallotDataService;

/**
 * Web service for handling text for internationalization of ballot.
 */
@Path("api/v1/voting/authenticate/ballottexts")
@Stateless
public class BallotTextResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotTextResource.class);

	private final ObjectMapper objectMapper;
	private final TrackIdInstance trackIdInstance;

	private final BallotDataService ballotDataService;

	@Inject
	public BallotTextResource(
			final ObjectMapper objectMapper,
			final TrackIdInstance trackIdInstance,
			final BallotDataService ballotDataService) {
		this.objectMapper = objectMapper;
		this.trackIdInstance = trackIdInstance;
		this.ballotDataService = ballotDataService;
	}

	/**
	 * Return a ballot text given the tenant, election event and the ballot identifiers.
	 *
	 * @param trackingId      - the track id to be used for logging purposes.
	 * @param electionEventId - the election event identifier.
	 * @param ballotId        - the ballot identifier.
	 * @param request         - the http servlet request.
	 * @return Returns the corresponding ballot text for the tenantId, electionEventId and ballotId.
	 * @throws ResourceNotFoundException if the ballot is not found.
	 */
	@GET
	@Path("electionevent/{electionEventId}/ballot/{ballotId}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getBallotTexts(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_BALLOT_ID)
			final String ballotId,
			@Context
			final HttpServletRequest request) throws ResourceNotFoundException, JsonProcessingException {

		trackIdInstance.setTrackId(trackingId);
		validateUUID(electionEventId);
		validateUUID(ballotId);

		final String ballotTexts = ballotDataService.findBallotTextByElectionEventIdAndBallotId(electionEventId, ballotId);

		LOGGER.info("Ballot text found. [electionEventId: {}, ballotId: {}].", electionEventId, ballotId);

		final String ballotTextsJson = objectMapper.writeValueAsString(ballotTexts);

		return Response.ok().entity(ballotTextsJson).build();
	}
}
