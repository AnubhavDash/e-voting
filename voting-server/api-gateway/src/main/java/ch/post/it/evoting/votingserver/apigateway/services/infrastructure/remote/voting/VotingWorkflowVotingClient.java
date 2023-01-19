/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.commons.ui.Constants;

import jakarta.validation.constraints.NotNull;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;

/**
 * The interface of the voting workflow client for voting.
 */
public interface VotingWorkflowVotingClient {

	@GET("electionevent/{electionEventId}/credentialId/{credentialId}/authenticate")
	Call<JsonNode> authenticate(
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			String credentialId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId);

}
