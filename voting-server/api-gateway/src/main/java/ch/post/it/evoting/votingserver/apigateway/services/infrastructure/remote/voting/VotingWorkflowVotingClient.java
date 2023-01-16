/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting;

import com.google.gson.JsonObject;

import ch.post.it.evoting.votingserver.commons.ui.Constants;

import jakarta.validation.constraints.NotNull;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * The interface of the voting workflow client for voting.
 */
public interface VotingWorkflowVotingClient {

	@POST("{pathTokens}/tenant/{tenantId}/electionevent/{electionEventId}")
	Call<JsonObject> getAuthenticationToken(
			@Path(Constants.PARAMETER_PATH_TOKENS)
			String pathTokens,
			@Path(Constants.PARAMETER_VALUE_TENANT_ID)
			String tenantId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			@Body
			RequestBody credentialInformationJsonString);

	@POST("{pathChoiceCodes}/tenant/{tenantId}/electionevent/{electionEventId}/votingcard/{votingCardId}")
	Call<JsonObject> getChoiceCodes(
			@Path(Constants.PARAMETER_PATH_CHOICE_CODES)
			String pathChoiceCodes,
			@Path(Constants.PARAMETER_VALUE_TENANT_ID)
			String tenantId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_VOTING_CARD_ID)
			String votingCardId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			@Body
			RequestBody voterInformationJsonString);

	@POST("{pathCastCodes}/tenant/{tenantId}/electionevent/{electionEventId}/votingcard/{votingCardId}")
	Call<JsonObject> getCastCodeMessage(
			@Path(Constants.PARAMETER_PATH_CAST_CODES)
			String pathCastCodes,
			@Path(Constants.PARAMETER_VALUE_TENANT_ID)
			String tenantId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_VOTING_CARD_ID)
			String votingCardId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			@Body
			RequestBody voterInformationJsonString);

}
