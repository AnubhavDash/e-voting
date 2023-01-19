/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.ws.operation.voting.confirmvote;

import java.io.InputStream;

import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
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
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.InputStreamTypedOutput;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdGenerator;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.util.PropertiesFileReader;

import jakarta.validation.constraints.NotNull;
import okhttp3.RequestBody;

@Stateless(name = "ag-ConfirmationResource")
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
@Path(RestApplication.API_OV_VOTING_BASEURI)
public class ConfirmationResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(ConfirmationResource.class);

	private static final PropertiesFileReader PROPERTIES = PropertiesFileReader.getInstance();
	private static final String CONFIRMATION_PATH = PROPERTIES.getPropertyValue("CAST_CODE_PATH");

	private final TrackIdGenerator trackIdGenerator;
	private final VoteVerificationClient voteVerificationClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	@Inject
	ConfirmationResource(
			final TrackIdGenerator trackIdGenerator,
			final VoteVerificationClient voteVerificationClient) {
		this.trackIdGenerator = trackIdGenerator;
		this.voteVerificationClient = voteVerificationClient;
	}

	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(RestApplication.MEDIA_TYPE_JSON_UTF_8)
	@Path("/confirm")
	public Response confirm(
			@PathParam(RestApplication.PARAMETER_VALUE_VERSION)
			final String version,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_ID)
			final String verificationCardId,
			@NotNull
			final InputStream confirmationKey,
			@Context
			final HttpServletRequest request) {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);
		final String trackingId = trackIdGenerator.generate();

		final RequestBody body = new InputStreamTypedOutput(MediaType.APPLICATION_JSON, confirmationKey);
		try {
			final JsonNode processResponse = RetrofitConsumer.processResponse(
					voteVerificationClient.retrieveShortVoteCastCode(CONFIRMATION_PATH, electionEventId, verificationCardSetId, credentialId,
							verificationCardId, xForwardedFor, trackingId, body));
			return Response.ok().entity(processResponse.toString()).build();
		} catch (final RetrofitException rfE) {
			LOGGER.error("Error trying to retrieve short Vote Cast Code.", rfE);
			return Response.status(rfE.getHttpCode()).build();
		}
	}
}
