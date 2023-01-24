/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.ws.operation.configuration;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.admin.VoteVerificationAdminClient;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting.VoteVerificationClient;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.ChunkedRequestBodyCreator;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitConsumer;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RetrofitException;
import ch.post.it.evoting.votingserver.commons.ui.Constants;

import okhttp3.RequestBody;

@Stateless(name = "ag-VoterAuthenticationDataResource")
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
@Path("/vv/api/v1/configuration/voterauthenticationdata")
public class VoterAuthenticationDataResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterAuthenticationDataResource.class);

	private final VoteVerificationClient voteVerificationClient;
	private final VoteVerificationAdminClient voteVerificationAdminClient;

	@Inject
	public VoterAuthenticationDataResource(
			final VoteVerificationClient voteVerificationClient,
			final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationClient = voteVerificationClient;
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@POST
	@Path("electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response uploadVoterAuthenticationData(
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@NotNull
			final byte[] setupComponentVoterAuthenticationDataPayload) {

		final RequestBody body = ChunkedRequestBodyCreator.forJsonPayload(setupComponentVoterAuthenticationDataPayload);

		try {
			RetrofitConsumer.processResponse(
					voteVerificationAdminClient.uploadSetupComponentVoterAuthenticationData(electionEventId, verificationCardSetId, body));
			return Response.ok().build();
		} catch (final RetrofitException e) {
			LOGGER.error("Error trying upload voter authentication data. [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
					verificationCardSetId, e);
			return Response.status(e.getHttpCode()).build();
		}
	}

	@GET
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Path("electionevent/{electionEventId}/credentialid/{credentialId}")
	public Response getVoterAuthenticationData(
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId) {

		validateUUID(electionEventId);
		checkNotNull(credentialId);

		try {
			final JsonNode processResponse = RetrofitConsumer.processResponse(
					voteVerificationClient.getVoterAuthenticationData(electionEventId, credentialId));
			return Response.ok().entity(processResponse.toString()).build();
		} catch (final RetrofitException rfE) {
			LOGGER.error("Error trying to get voter authentication data.", rfE);
			return Response.status(rfE.getHttpCode()).build();
		}
	}

}
