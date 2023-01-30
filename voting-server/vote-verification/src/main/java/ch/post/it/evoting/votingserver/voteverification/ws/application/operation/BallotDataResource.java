/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.ws.application.operation;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.domain.configuration.BallotDataPayload;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.ui.ws.rs.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.voteverification.service.BallotDataService;

import jakarta.validation.constraints.NotNull;

/**
 * Web service for handling ballot data resource.
 */
@Path("api/v1/configuration/ballotdata")
@Stateless
public class BallotDataResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotDataResource.class);

	private final TrackIdInstance trackIdInstance;
	private final BallotDataService ballotDataService;

	@Inject
	public BallotDataResource(
			final TrackIdInstance trackIdInstance,
			final BallotDataService ballotDataService) {
		this.trackIdInstance = trackIdInstance;
		this.ballotDataService = ballotDataService;
	}

	/**
	 * Save data for a ballot given the tenant, the election event id and the ballot id.
	 *
	 * @param electionEventId   - the election event identifier.
	 * @param ballotId          - the ballot identifier.
	 * @param ballotDataPayload - the data for a ballot.
	 * @return Returns status 200 on success.
	 */
	@POST
	@Path("/electionevent/{electionEventId}/ballot/{ballotId}")
	@Consumes(MediaType.APPLICATION_JSON)
	public Response saveBallotData(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_BALLOT_ID)
			final String ballotId,
			@NotNull
			final BallotDataPayload ballotDataPayload) {

		trackIdInstance.setTrackId(trackingId);
		validateUUID(electionEventId);
		validateUUID(ballotId);

		try {
			ballotDataService.saveBallotData(ballotDataPayload);
			LOGGER.info("Ballot data saved. [electionEventId: {}, ballotId: {}].", electionEventId, ballotId);
		} catch (final DuplicateEntryException ex) {
			LOGGER.warn("Duplicate entry tried to be inserted for ballot data. [electionEventId: {}, ballotId: {}].", electionEventId, ballotId, ex);
		}

		return Response.ok().build();

	}
}
