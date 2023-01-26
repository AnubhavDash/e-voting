/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.votingserver.commons.ui.Constants;

import jakarta.validation.constraints.NotNull;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface VoteVerificationClient {

	@POST("{pathChoiceCodes}/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/credentialId/{credentialId}/verificationcard/{verificationCardId}")
	Call<JsonNode> retrieveShortChoiceReturnCodes(
			@Path(Constants.PARAMETER_PATH_CHOICE_CODES)
			String pathChoiceCodes,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			String verificationSetCardId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			String credentialId,
			@Path(Constants.PARAMETER_VALUE_VERIFICATION_CARD_ID)
			String verificationCardId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			@Body
			RequestBody voteWithBallotId);

	@POST("{pathCastCodes}/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/credentialId/{credentialId}/verificationcard/{verificationCardId}")
	Call<JsonNode> retrieveShortVoteCastCode(
			@Path(Constants.PARAMETER_PATH_CAST_CODES)
			String pathCastCodes,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			String verificationSetCardId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			String credentialId,
			@Path(Constants.PARAMETER_VALUE_VERIFICATION_CARD_ID)
			String verificationCardId,
			@NotNull
			@Header(Constants.PARAMETER_X_FORWARDED_FOR)
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			@Body
			RequestBody confirmationKey);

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
			String xForwardedFor,
			@NotNull
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId);

}
