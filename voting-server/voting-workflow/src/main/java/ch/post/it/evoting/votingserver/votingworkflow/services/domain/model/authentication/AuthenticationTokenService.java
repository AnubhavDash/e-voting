/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication;

import java.io.IOException;

import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import javax.json.JsonValue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.cryptoprimitives.domain.election.CombinedCorrectnessInformation;
import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.domain.configuration.VerificationCardKeystore;
import ch.post.it.evoting.domain.election.VotingClientPublicKeysData;
import ch.post.it.evoting.domain.election.validation.ValidationError;
import ch.post.it.evoting.domain.election.validation.ValidationErrorType;
import ch.post.it.evoting.domain.election.validation.ValidationResult;
import ch.post.it.evoting.votingserver.commons.beans.challenge.CredentialInformation;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ApplicationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.util.JsonUtils;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotTextRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.state.VotingCardStates;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.votingclientpublickeys.VotingClientPublicKeysRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote.VerificationCardKeystoreRepository;

/**
 * Service for generating the authentication token.
 */
@Stateless
public class AuthenticationTokenService {

	private static final String BALLOT = "ballot";
	private static final String BALLOT_TEXTS = "ballotTexts";
	private static final String CI_SELECTIONS = "ciSelections";
	private static final String VALIDATION_ERROR = "validationError";
	private static final String CI_VOTING_OPTIONS = "ciVotingOptions";
	private static final String VOTING_CARD_STATE = "votingCardState";
	private static final String VERIFICATION_CARD = "verificationCard";
	private static final String AUTHENTICATION_TOKEN = "authenticationToken";
	private static final String ACTUAL_VOTING_OPTIONS = "actualVotingOptions";
	private static final String ENCODED_VOTING_OPTIONS = "encodedVotingOptions";
	private static final String TOTAL_NUMBER_OF_WRITE_INS = "totalNumberOfWriteIns";
	private static final String VOTING_CLIENT_PUBLIC_KEYS = "votingClientPublicKeys";
	private static final String VERIFICATION_CARD_KEYSTORE = "verificationCardKeystore";

	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();

	@EJB
	private BallotRepository ballotRepository;
	@EJB
	private BallotTextRepository ballotTextRepository;
	@EJB
	private AuthenticationTokenRepository authenticationTokenRepository;
	@EJB
	private VotingClientPublicKeysRepository votingClientPublicKeysRepository;
	@EJB
	private VerificationCardKeystoreRepository verificationCardKeystoreRepository;

	/**
	 * Gets the authentication token which matches with the given parameters.
	 *
	 * @param tenantId              - the tenant identifier.
	 * @param electionEventId       - the election event identifier.
	 * @param credentialInformation - the credential information.
	 * @return json object representing the authentication token.
	 */
	public JsonObject getAuthenticationToken(final String tenantId, final String electionEventId, final CredentialInformation credentialInformation)
			throws ApplicationException, ResourceNotFoundException, IOException {

		// build the authentication token
		final AuthenticationTokenMessage authTokenMessage = buildAuthenticationToken(tenantId, electionEventId, credentialInformation);

		// assuming the authToken is always present even if it fails 'validation'
		// auth token
		final AuthenticationToken authToken = authTokenMessage.getAuthenticationToken();
		final JsonObject authTokenJsonObject = JsonUtils.getJsonObject(objectMapper.writeValueAsString(authToken));

		// always include the validation result
		final ValidationError validation = authTokenMessage.getValidationError() != null ?
				authTokenMessage.getValidationError() :
				new ValidationError(ValidationErrorType.SUCCESS);
		final JsonValue validationJson = JsonUtils.getJsonObject(objectMapper.writeValueAsString(validation));

		// create object response
		final JsonObjectBuilder authTokenObjectBuilder = Json.createObjectBuilder();
		authTokenObjectBuilder.add(AUTHENTICATION_TOKEN, authTokenJsonObject).add(VALIDATION_ERROR, validationJson)
				.add(VOTING_CARD_STATE, VotingCardStates.NOT_SENT.name());

		// Always add the ballot information to the result so that the FE can show the ballot info
		addBallotAndVerificationDataToAuthToken(tenantId, electionEventId, authToken, authTokenObjectBuilder);

		return authTokenObjectBuilder.build();
	}

	public ValidationResult validateAuthenticationToken(final String tenantId, final String electionEventId, final String votingCardId,
			final String authenticationToken) throws IOException, ResourceNotFoundException, ApplicationException {

		return authenticationTokenRepository.validateAuthenticationToken(tenantId, electionEventId, votingCardId, authenticationToken);
	}

	private AuthenticationTokenMessage buildAuthenticationToken(final String tenantId, final String electionEventId,
			final CredentialInformation credentialInformation) throws ResourceNotFoundException, ApplicationException {
		return authenticationTokenRepository.getAuthenticationToken(tenantId, electionEventId, credentialInformation);
	}

	private VerificationCardKeystore getVerificationCardKeystore(final String electionEventId, final String verificationCardSetId,
			final String verificationCardId) throws ResourceNotFoundException {
		return verificationCardKeystoreRepository.findByElectionEventIdAndVerificationCardSetIdAndVerificationCardId(
				electionEventId, verificationCardSetId, verificationCardId);
	}

	private JsonValue getBallotTexts(final String tenantId, final String electionEventId, final String ballotId)
			throws ResourceNotFoundException {
		final String ballotTextsJson = ballotTextRepository.findByTenantIdElectionEventIdBallotId(tenantId, electionEventId, ballotId);
		final JsonObject ballotTextsJsonObject = JsonUtils.getJsonObject(ballotTextsJson);
		return ballotTextsJsonObject.getJsonArray(BALLOT_TEXTS);
	}

	private JsonObject getVotingClientPublicKeysJson(final String tenantId, final String electionEventId, final String verificationCardSetId)
			throws ResourceNotFoundException, IOException {
		final VotingClientPublicKeysData votingClientPublicKeys = votingClientPublicKeysRepository.findByTenantElectionEventVerificationCardSetId(
				tenantId, electionEventId, verificationCardSetId);
		return JsonUtils.getJsonObject(objectMapper.writeValueAsString(votingClientPublicKeys));
	}

	private JsonObject getVerificationCardJson(final String electionEventId, final AuthenticationToken authToken, final String verificationCardSetId,
			final String ballotString) throws JsonProcessingException, ResourceNotFoundException {
		final String verificationCardId = authToken.getVoterInformation().getVerificationCardId();

		final VerificationCardKeystore verificationCardKeystore = getVerificationCardKeystore(electionEventId, verificationCardSetId,
				verificationCardId);

		final Ballot ballot = objectMapper.readValue(ballotString, Ballot.class);
		final JsonArray encodedVotingOptionsJson = JsonUtils.getJsonArray(objectMapper.writeValueAsString(ballot.getEncodedVotingOptions()));
		final JsonArray actualVotingOptionsJson = JsonUtils.getJsonArray(objectMapper.writeValueAsString(ballot.getActualVotingOptions()));

		final CombinedCorrectnessInformation combinedCorrectnessInformation = new CombinedCorrectnessInformation(ballot);
		final JsonArray ciSelectionsJson = JsonUtils.getJsonArray(
				objectMapper.writeValueAsString(combinedCorrectnessInformation.getCorrectnessInformationSelections()));
		final JsonArray ciVotingOptionsJson = JsonUtils.getJsonArray(
				objectMapper.writeValueAsString(combinedCorrectnessInformation.getCorrectnessInformationVotingOptions()));

		return Json.createObjectBuilder()
				.add("id", verificationCardId)
				.add(VERIFICATION_CARD_KEYSTORE, verificationCardKeystore.verificationCardKeystore())
				.add(ENCODED_VOTING_OPTIONS, encodedVotingOptionsJson)
				.add(ACTUAL_VOTING_OPTIONS, actualVotingOptionsJson)
				.add(CI_SELECTIONS, ciSelectionsJson)
				.add(CI_VOTING_OPTIONS, ciVotingOptionsJson)
				.add(TOTAL_NUMBER_OF_WRITE_INS, combinedCorrectnessInformation.getTotalNumberOfWriteInOptions())
				.build();
	}

	/**
	 * Add the ballot and verification information to the authentication token.
	 *
	 * @param tenantId               the tenant
	 * @param electionEventId        the election
	 * @param authToken              the original authentication token
	 * @param authTokenObjectBuilder the resulting authentication object
	 */
	private void addBallotAndVerificationDataToAuthToken(final String tenantId, final String electionEventId, final AuthenticationToken authToken,
			final JsonObjectBuilder authTokenObjectBuilder) throws ResourceNotFoundException, IOException {

		final String verificationCardSetId = authToken.getVoterInformation().getVerificationCardSetId();

		// Get ballot representation extracting the info from the token
		final String ballotId = authToken.getVoterInformation().getBallotId();
		final String ballotString = ballotRepository.findByTenantIdElectionEventIdBallotId(tenantId, electionEventId, ballotId);
		final JsonValue ballotJson = JsonUtils.getJsonObject(ballotString);

		// Get ballot texts
		final JsonValue ballotTextsJson = getBallotTexts(tenantId, electionEventId, ballotId);

		// Get voting client public keys
		final JsonValue votingClientPublicKeys = getVotingClientPublicKeysJson(tenantId, electionEventId, verificationCardSetId);

		// Get the verification card keystore
		final JsonObject verificationCardJson = getVerificationCardJson(electionEventId, authToken, verificationCardSetId, ballotString);

		authTokenObjectBuilder
				.add(BALLOT, ballotJson)
				.add(BALLOT_TEXTS, ballotTextsJson)
				.add(VERIFICATION_CARD, verificationCardJson)
				.add(VOTING_CLIENT_PUBLIC_KEYS, votingClientPublicKeys);
	}
}
