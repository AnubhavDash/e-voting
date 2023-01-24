/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.authentication;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

import javax.ejb.Stateless;
import javax.inject.Inject;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.cryptoprimitives.domain.election.CombinedCorrectnessInformation;
import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.domain.configuration.VerificationCardKeystore;
import ch.post.it.evoting.domain.election.VotingClientPublicKeysData;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.ballot.BallotTextRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.state.VotingCardStates;
import ch.post.it.evoting.votingserver.votingworkflow.services.domain.model.votingclientpublickeys.VotingClientPublicKeysRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote.VerificationCardKeystoreRepository;
import ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote.VoterAuthenticationDataRepository;

/**
 * Service for generating the authentication token.
 */
@Stateless
public class AuthenticationService {

	private static final String VOTER_AUTHENTICATION_DATA = "voterAuthenticationData";
	private static final String BALLOT = "ballot";
	private static final String CI_SELECTIONS = "ciSelections";
	private static final String CI_VOTING_OPTIONS = "ciVotingOptions";
	private static final String VOTING_CARD_STATE = "votingCardState";
	private static final String VERIFICATION_CARD = "verificationCard";
	private static final String ACTUAL_VOTING_OPTIONS = "actualVotingOptions";
	private static final String ENCODED_VOTING_OPTIONS = "encodedVotingOptions";
	private static final String BALLOT_TEXTS = "ballotTexts";
	private static final String TOTAL_NUMBER_OF_WRITE_INS = "totalNumberOfWriteIns";
	private static final String VOTING_CLIENT_PUBLIC_KEYS = "votingClientPublicKeys";
	private static final String VERIFICATION_CARD_KEYSTORE = "verificationCardKeystore";

	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();

	private final BallotRepository ballotRepository;
	private final BallotTextRepository ballotTextRepository;
	private final VotingClientPublicKeysRepository votingClientPublicKeysRepository;
	private final VoterAuthenticationDataRepository voterAuthenticationDataRepository;
	private final VerificationCardKeystoreRepository verificationCardKeystoreRepository;

	@Inject
	public AuthenticationService(
			final BallotRepository ballotRepository,
			final BallotTextRepository ballotTextRepository,
			final VotingClientPublicKeysRepository votingClientPublicKeysRepository,
			final VoterAuthenticationDataRepository voterAuthenticationDataRepository,
			final VerificationCardKeystoreRepository verificationCardKeystoreRepository) {

		this.ballotRepository = ballotRepository;
		this.ballotTextRepository = ballotTextRepository;
		this.votingClientPublicKeysRepository = votingClientPublicKeysRepository;
		this.voterAuthenticationDataRepository = voterAuthenticationDataRepository;
		this.verificationCardKeystoreRepository = verificationCardKeystoreRepository;
	}

	/**
	 * Gets the authentication token which matches with the given parameters.
	 *
	 * @param electionEventId - the election event identifier.
	 * @param credentialId    - the credential identifier.
	 * @return json object representing the authentication token.
	 */
	public JsonNode authenticate(final String electionEventId, final String credentialId)
			throws ResourceNotFoundException, IOException {

		// create object response
		final ObjectNode responseObjectNode = objectMapper.createObjectNode();
		responseObjectNode.put(VOTING_CARD_STATE, VotingCardStates.NOT_SENT.name());

		// Always add the ballot information to the result so that the FE can show the ballot info
		addBallotAndVerificationData(electionEventId, credentialId, responseObjectNode);

		return responseObjectNode;
	}

	private VerificationCardKeystore getVerificationCardKeystore(final String electionEventId, final String verificationCardSetId,
			final String verificationCardId) throws ResourceNotFoundException {
		return verificationCardKeystoreRepository.findByElectionEventIdAndVerificationCardSetIdAndVerificationCardId(
				electionEventId, verificationCardSetId, verificationCardId);
	}

	private JsonNode getBallotTexts(final String electionEventId, final String ballotId)
			throws ResourceNotFoundException, JsonProcessingException {
		final String ballotTextJson = ballotTextRepository.findByTenantIdElectionEventIdBallotId("100", electionEventId, ballotId);
		final JsonNode ballotTextJsonObject = objectMapper.readTree(ballotTextJson);
		return ballotTextJsonObject.withArray(BALLOT_TEXTS);
	}

	private JsonNode getVotingClientPublicKeysJson(final String electionEventId, final String verificationCardSetId)
			throws ResourceNotFoundException, IOException {
		final VotingClientPublicKeysData votingClientPublicKeys = votingClientPublicKeysRepository.findByTenantElectionEventVerificationCardSetId(
				"100", electionEventId, verificationCardSetId);
		return objectMapper.readTree(objectMapper.writeValueAsString(votingClientPublicKeys));
	}

	private ObjectNode getVerificationCardJson(final String electionEventId, final String verificationCardSetId, final String verificationCardId,
			final Ballot ballot) throws JsonProcessingException, ResourceNotFoundException {
		final VerificationCardKeystore verificationCardKeystore = getVerificationCardKeystore(electionEventId, verificationCardSetId,
				verificationCardId);
		final JsonNode encodedVotingOptionsJson = objectMapper.readTree(objectMapper.writeValueAsString(ballot.getEncodedVotingOptions()));
		final JsonNode actualVotingOptionsJson = objectMapper.readTree(objectMapper.writeValueAsString(ballot.getActualVotingOptions()));
		final CombinedCorrectnessInformation combinedCorrectnessInformation = new CombinedCorrectnessInformation(ballot);

		final JsonNode ciSelectionsJson = objectMapper.readTree(
				objectMapper.writeValueAsString(getCorrectnessInformationSelections(combinedCorrectnessInformation)));
		final JsonNode ciVotingOptionsJson = objectMapper.readTree(
				objectMapper.writeValueAsString(getCorrectnessInformationVotingOptions(combinedCorrectnessInformation)));
		final ObjectNode verificationCardJson = objectMapper.createObjectNode();
		verificationCardJson.put("id", verificationCardId);
		verificationCardJson.put(VERIFICATION_CARD_KEYSTORE, verificationCardKeystore.verificationCardKeystore());
		verificationCardJson.set(ENCODED_VOTING_OPTIONS, encodedVotingOptionsJson);
		verificationCardJson.set(ACTUAL_VOTING_OPTIONS, actualVotingOptionsJson);
		verificationCardJson.set(CI_SELECTIONS, ciSelectionsJson);
		verificationCardJson.set(CI_VOTING_OPTIONS, ciVotingOptionsJson);
		verificationCardJson.put(TOTAL_NUMBER_OF_WRITE_INS, combinedCorrectnessInformation.getTotalNumberOfWriteInOptions());

		return verificationCardJson;
	}

	/**
	 * Add the ballot and verification information to the authentication token.
	 *
	 * @param electionEventId    the election
	 * @param credentialId       the credential identifier
	 * @param responseObjectNode the resulting authentication object
	 */
	private void addBallotAndVerificationData(final String electionEventId, final String credentialId,
			final ObjectNode responseObjectNode) throws ResourceNotFoundException, IOException {

		final SetupComponentVoterAuthenticationData voterAuthenticationData = voterAuthenticationDataRepository.findByElectionEventIdAndCredentialId(
				electionEventId, credentialId);

		final String verificationCardSetId = voterAuthenticationData.verificationCardSetId();

		// Get ballot representation extracting the info from the token
		final String ballotId = voterAuthenticationData.ballotId();
		final String ballotString = ballotRepository.findByTenantIdElectionEventIdBallotId("100", electionEventId, ballotId);
		final Ballot ballot = objectMapper.readValue(ballotString, Ballot.class);

		final JsonNode ballotJson = objectMapper.readTree(ballotString);

		// Get ballot texts
		final JsonNode ballotTextSignatureJson = getBallotTexts(electionEventId, ballotId);

		// Get the verification card keystore
		final String verificationCardId = voterAuthenticationData.verificationCardId();
		final ObjectNode verificationCardJson = getVerificationCardJson(electionEventId, verificationCardSetId, verificationCardId, ballot);

		// Get voting client public keys
		final JsonNode votingClientPublicKeys = getVotingClientPublicKeysJson(electionEventId, verificationCardSetId);

		final JsonNode voterAuthenticationDataJson = objectMapper.readTree(objectMapper.writeValueAsString(voterAuthenticationData));

		responseObjectNode.set(VOTER_AUTHENTICATION_DATA, voterAuthenticationDataJson);
		responseObjectNode.set(BALLOT, ballotJson);
		responseObjectNode.set(BALLOT_TEXTS, ballotTextSignatureJson);
		responseObjectNode.set(VERIFICATION_CARD, verificationCardJson);
		responseObjectNode.set(VOTING_CLIENT_PUBLIC_KEYS, votingClientPublicKeys);
	}

	private List<String> getCorrectnessInformationSelections(final CombinedCorrectnessInformation combinedCorrectnessInformation) {
		return IntStream.range(0, combinedCorrectnessInformation.getTotalNumberOfSelections())
				.boxed()
				.map(combinedCorrectnessInformation::getCorrectnessIdForSelectionIndex)
				.toList();
	}

	private List<String> getCorrectnessInformationVotingOptions(final CombinedCorrectnessInformation combinedCorrectnessInformation) {
		return IntStream.range(0, combinedCorrectnessInformation.getTotalNumberOfVotingOptions())
				.boxed()
				.map(combinedCorrectnessInformation::getCorrectnessIdForVotingOptionIndex)
				.toList();
	}

}
