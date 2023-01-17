/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.electioninformation.ws.application.operation;

import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationExceptionMessages;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.ui.ws.rs.persistence.ErrorCodes;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballot.Ballot;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballot.BallotData;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballot.BallotRepository;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballot.BallotText;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballot.BallotTextRepository;

import jakarta.validation.constraints.NotNull;

/**
 * Web service for handling ballot data resource.
 */
@Path("/ballotdata")
@Stateless
public class BallotDataResource {

	private static final String RESOURCE_NAME = "ballotdata";

	private static final String QUERY_PARAMETER_TENANT_ID = "tenantId";

	private static final String QUERY_PARAMETER_ELECTION_EVENT_ID = "electionEventId";

	private static final String QUERY_PARAMETER_BALLOT_ID = "ballotId";

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotDataResource.class);
	@EJB
	private BallotRepository ballotRepository;
	@EJB
	private BallotTextRepository ballotTextRepository;

	@Inject
	private TrackIdInstance trackIdInstance;

	/**
	 * Save data for a ballot given the tenant, the election event id and the ballot identifier.
	 *
	 * @param tenantId        - the tenant identifier.
	 * @param electionEventId - the election event identifier.
	 * @param ballotId        - the ballot identifier.
	 * @param ballotData      - the data for a ballot.
	 * @param request         - the http servlet request.
	 * @return Returns status 200 on success.
	 * @throws ApplicationException if the input parameters are not valid.
	 */
	@POST
	@Path("tenant/{tenantId}/electionevent/{electionEventId}/ballot/{ballotId}")
	@Consumes(MediaType.APPLICATION_JSON)
	public Response saveBallotData(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final
			String trackingId,
			@PathParam(QUERY_PARAMETER_TENANT_ID)
			final String tenantId,
			@PathParam(QUERY_PARAMETER_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(QUERY_PARAMETER_BALLOT_ID)
			final String ballotId,
			@NotNull
			final BallotData ballotData,
			@Context
			final HttpServletRequest request) throws ApplicationException {

		// set the track id to be logged
		trackIdInstance.setTrackId(trackingId);
		validateParameters(tenantId, electionEventId, ballotId);

		try {
			final Ballot ballot = new Ballot();
			ballot.setBallotId(ballotId);
			ballot.setElectionEventId(electionEventId);
			ballot.setTenantId(tenantId);
			ballot.setJson(ballotData.getBallot());
			ballotRepository.save(ballot);
			LOGGER.info("Ballot data saved. [tenantId: {}, electionEventId: {}, ballotId: {}].", tenantId, electionEventId, ballotId);
		} catch (final DuplicateEntryException ex) {
			LOGGER.warn("Duplicate entry tried to be inserted for ballot. [tenantId: {}, electionEventId: {}, ballotId: {}].", tenantId,
					electionEventId, ballotId, ex);
		}

		try {
			final BallotText ballotText = new BallotText();
			ballotText.setBallotId(ballotId);
			ballotText.setElectionEventId(electionEventId);
			ballotText.setTenantId(tenantId);
			ballotText.setJson(ballotData.getBallottext());
			ballotTextRepository.save(ballotText);
			LOGGER.info("BallotTexts data saved. [tenantId: {}, electionEventId: {}, ballotId: {}].", tenantId, electionEventId, ballotId);
		} catch (final DuplicateEntryException ex) {
			LOGGER.warn("Duplicate entry tried to be inserted for ballotText. [tenantId: {}, electionEventId: {}, ballotId: {}].", tenantId,
					electionEventId, ballotId, ex);
		}

		return Response.ok().build();
	}

	// Validate parameters.
	private void validateParameters(final String tenantId, final String electionEventId, final String ballotId) throws ApplicationException {
		if (tenantId == null || tenantId.isEmpty()) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_QUERY_PARAMETER_IS_NULL, RESOURCE_NAME,
					ErrorCodes.MISSING_QUERY_PARAMETER, QUERY_PARAMETER_TENANT_ID);
		}

		if (electionEventId == null || electionEventId.isEmpty()) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_QUERY_PARAMETER_IS_NULL, RESOURCE_NAME,
					ErrorCodes.MISSING_QUERY_PARAMETER, QUERY_PARAMETER_ELECTION_EVENT_ID);
		}

		if (ballotId == null || ballotId.isEmpty()) {
			throw new ApplicationException(ApplicationExceptionMessages.EXCEPTION_MESSAGE_QUERY_PARAMETER_IS_NULL, RESOURCE_NAME,
					ErrorCodes.MISSING_QUERY_PARAMETER, QUERY_PARAMETER_BALLOT_ID);
		}
	}
}
