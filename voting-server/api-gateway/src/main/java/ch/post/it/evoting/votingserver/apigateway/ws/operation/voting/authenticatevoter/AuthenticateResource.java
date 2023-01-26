/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.ws.operation.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting.VoteVerificationClient;
import ch.post.it.evoting.votingserver.apigateway.ws.RestApplication;
import ch.post.it.evoting.votingserver.apigateway.ws.proxy.XForwardedForFactory;
import ch.post.it.evoting.votingserver.apigateway.ws.proxy.XForwardedForFactoryImpl;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdGenerator;
import ch.post.it.evoting.votingserver.commons.ui.Constants;

@Stateless(name = "ag-AuthenticateResource")
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
@Path(RestApplication.API_OV_VOTING_BASEURI_AUTH)
public class AuthenticateResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(AuthenticateResource.class);

	private final TrackIdGenerator trackIdGenerator;
	private final VoteVerificationClient voteVerificationClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	@Inject
	AuthenticateResource(
			final TrackIdGenerator trackIdGenerator,
			final VoteVerificationClient voteVerificationClient) {
		this.trackIdGenerator = trackIdGenerator;
		this.voteVerificationClient = voteVerificationClient;
	}

	@GET
	@Path("/authenticate")
	@Produces(RestApplication.MEDIA_TYPE_JSON_UTF_8)
	@Consumes(MediaType.APPLICATION_JSON)
	public Response authenticate(
			@PathParam(RestApplication.PARAMETER_VALUE_VERSION)
			final String version,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId,
			@Context
			final HttpServletRequest request) {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);
		final String trackingId = trackIdGenerator.generate();

		validateUUID(electionEventId);
		checkNotNull(credentialId);

		try {
			final JsonNode processResponse = RetrofitConsumer.processResponse(
					voteVerificationClient.authenticate(electionEventId, credentialId, xForwardedFor, trackingId));
			return Response.ok().entity(processResponse.toString()).build();
		} catch (final RetrofitException rfE) {
			LOGGER.error("Error trying to authenticate.", rfE);
			return Response.status(rfE.getHttpCode()).build();
		}
	}
}
