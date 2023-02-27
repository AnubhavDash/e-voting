/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.common.Constants;

import jakarta.validation.constraints.NotNull;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface VoteVerificationClient {

	@POST("api/v1/configuration/voterauthenticationdata/electionevent/{electionEventId}/credentialid/{credentialId}")
	Call<JsonNode> getVoterAuthenticationData(
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId);

	@GET("electionevent/{electionEventId}/credentialId/{credentialId}/authenticate")
	Call<JsonNode> authenticate(
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			String credentialId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor);

}
