/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.domain.election.VotingClientPublicKeysData;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.ui.Constants;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;

/**
 * The Interface for vote verification client.
 */
public interface VoteVerificationClient {

	/**
	 * Find the voting client public keys given an election event.
	 *
	 * @param trackId                      the track id for logging purposes.
	 * @param setupComponentPublicKeysPath the election event context path.
	 * @param tenantId                     the tenant id.
	 * @param electionEventId              the election event id.
	 * @return the voting client public keys for the given election event id.
	 * @throws ResourceNotFoundException when the webservice fails
	 */
	@GET("{setupComponentPublicKeysPath}/tenant/{tenantId}/electionevent/{electionEventId}")
	Call<VotingClientPublicKeysData> getVotingClientPublicKeys(
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			final String trackId,
			@Path(Constants.PARAMETER_SETUP_COMPONENT_PUBLIC_KEYS_PATH)
			final String setupComponentPublicKeysPath,
			@Path(Constants.PARAMETER_VALUE_TENANT_ID)
			final String tenantId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId) throws ResourceNotFoundException;

	/**
	 * Find verification card keystore by election event, verification card set and verification card.
	 *
	 * @param trackId               the track id for logging purposes
	 * @param electionEventId       the election event id
	 * @param verificationCardSetId the verification card set id
	 * @param verificationCardId    the verification card id
	 * @return the verification card keystore for the given parameters.
	 * @throws ResourceNotFoundException when the webservice fails
	 */
	@GET("api/v1/voting/sendvote/verificationcardkeystores/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/verificationcard/{verificationCardId}")
	Call<ResponseBody> findVerificationCardKeystore(
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			String verificationCardSetId,
			@Path(Constants.VERIFICATION_CARD_ID)
			String verificationCardId) throws ResourceNotFoundException;

	/**
	 * Find the voter authentication data by election event id and credential id.
	 *
	 * @param electionEventId the election event id.
	 * @param credentialId    the credential id.
	 * @return the voter authentication data for the given parameters.
	 */
	@GET("api/v1/configuration/voterauthenticationdata/electionevent/{electionEventId}/credentialid/{credentialId}")
	Call<SetupComponentVoterAuthenticationData> findVoterAuthenticationData(
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			String credentialId);

	/**
	 * Find ballot text by election event id and ballot id.
	 *
	 * @param trackId         the track id
	 * @param electionEventId the election event id
	 * @param ballotId        the ballot id
	 * @return the string
	 * @throws ResourceNotFoundException the resource not found exception
	 */
	@GET("api/v1/voting/authenticate/ballottexts/electionevent/{electionEventId}/ballot/{ballotId}")
	Call<String> findBallotTexts(
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			String trackId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			String electionEventId,
			@Path(Constants.PARAMETER_VALUE_BALLOT_ID)
			String ballotId) throws ResourceNotFoundException;

	/**
	 * Find the ballot.
	 *
	 * @param trackId         the track id
	 * @param electionEventId the election event id
	 * @param ballotId        the ballot id
	 * @return the ballot
	 * @throws ResourceNotFoundException the resource not found exception
	 */
	@GET("api/v1/voting/authenticate/ballots/electionevent/{electionEventId}/ballot/{ballotId}")
	Call<Ballot> findBallot(
			@Header(Constants.PARAMETER_X_REQUEST_ID)
			final String trackId,
			@Path(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@Path(Constants.PARAMETER_VALUE_BALLOT_ID)
			final String ballotId) throws ResourceNotFoundException;

}
