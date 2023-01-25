/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.ws.operation.admin;

import java.io.UncheckedIOException;

import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.domain.configuration.BallotDataPayload;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.admin.VoteVerificationAdminClient;
import ch.post.it.evoting.votingserver.apigateway.ws.proxy.XForwardedForFactory;
import ch.post.it.evoting.votingserver.apigateway.ws.proxy.XForwardedForFactoryImpl;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.ChunkedRequestBodyCreator;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdGenerator;

import jakarta.validation.constraints.NotNull;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;

/**
 * Web service for handling ballot data resources.
 */
@Stateless(name = "ag-BallotDataResource")
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
@Path(BallotDataResource.RESOURCE_PATH)
public class BallotDataResource {

	static final String RESOURCE_PATH = "/vv/api/v1/configuration/ballotdata";
	private static final Logger LOGGER = LoggerFactory.getLogger(BallotDataResource.class);
	private static final String UPLOAD_BALLOT_DATA = "electionevent/{electionEventId}/ballot/{ballotId}";
	private static final String QUERY_PARAMETER_ELECTION_EVENT_ID = "electionEventId";
	private static final String QUERY_PARAMETER_BALLOT_ID = "ballotId";

	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();
	private final ObjectMapper objectMapper;
	private final TrackIdGenerator trackIdGenerator;
	private final VoteVerificationAdminClient voteVerificationAdminClient;

	@Inject
	BallotDataResource(
			final ObjectMapper objectMapper,
			final TrackIdGenerator trackIdGenerator,
			final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.objectMapper = objectMapper;
		this.trackIdGenerator = trackIdGenerator;
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@POST
	@Path(UPLOAD_BALLOT_DATA)
	@Consumes(MediaType.APPLICATION_JSON)
	public Response uploadBallotData(
			@PathParam(QUERY_PARAMETER_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(QUERY_PARAMETER_BALLOT_ID)
			final String ballotId,
			@NotNull
			final BallotDataPayload ballotDataPayload,
			@Context
			final HttpServletRequest request) {
		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);
		final String trackingId = trackIdGenerator.generate();

		final RequestBody body;
		try {
			body = ChunkedRequestBodyCreator.forJsonPayload(objectMapper.writeValueAsBytes(ballotDataPayload));
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException(
					String.format("Failed to serialize BallotDataPayload. [electionEventId: %s, ballotId: %s]", electionEventId, ballotId), e);
		}

		try (final ResponseBody responseBody = RetrofitConsumer.processResponse(
				voteVerificationAdminClient.uploadBallotData(electionEventId, ballotId, body, xForwardedFor, trackingId))) {
			return Response.ok().build();
		} catch (final RetrofitException e) {
			LOGGER.error(String.format("Error trying to save ballot data to vote-verification. [electionEventId: %s, ballotId: %s]", electionEventId,
					ballotId), e);
			return Response.status(e.getHttpCode()).build();
		}
	}
}
