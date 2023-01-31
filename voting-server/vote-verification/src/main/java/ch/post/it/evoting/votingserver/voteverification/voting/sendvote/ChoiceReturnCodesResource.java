/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.sendvote;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.UncheckedIOException;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.EncryptionGroupUtils;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.domain.ContextIds;
import ch.post.it.evoting.domain.EncryptedVerifiableVote;
import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.ElectionEventEntity;
import ch.post.it.evoting.votingserver.voteverification.service.ElectionEventService;

import jakarta.validation.constraints.NotNull;

/**
 * Web service for retrieving the short Choice Return Codes (in collaboration with the control components).
 */
@Stateless
@Path("/choicecodes")
public class ChoiceReturnCodesResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(ChoiceReturnCodesResource.class);

	private final ObjectMapper objectMapper;
	private final TrackIdInstance trackIdInstance;
	private final ElectionEventService electionEventService;
	private final ChoiceReturnCodesService choiceReturnCodesService;

	@Inject
	public ChoiceReturnCodesResource(
			final ObjectMapper objectMapper,
			final TrackIdInstance trackIdInstance,
			final ElectionEventService electionEventService,
			final ChoiceReturnCodesService choiceReturnCodesService) {
		this.objectMapper = objectMapper;
		this.trackIdInstance = trackIdInstance;
		this.electionEventService = electionEventService;
		this.choiceReturnCodesService = choiceReturnCodesService;
	}

	/**
	 * Retrieves the short Choice Return Codes for a given election event id and voting card id using a vote.
	 *
	 * @param trackingId            the track id to be used for logging purposes.
	 * @param electionEventId       the election event identifier.
	 * @param verificationCardSetId the verification card set identifier.
	 * @param credentialId          the credential id
	 * @param verificationCardId    the verification card identifier
	 * @param voteWithBallotIdJson  the vote json containing the ballot id.
	 * @return the short Vote Cast Return Code.
	 */
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Path("/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/credentialId/{credentialId}/verificationcard/{verificationCardId}")
	public ChoiceReturnCodesResponsePayload retrieveShortChoiceReturnCodes(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_ID)
			final String verificationCardId,
			@NotNull
			final String voteWithBallotIdJson) throws ResourceNotFoundException, IOException {

		// Set the track id to be logged.
		trackIdInstance.setTrackId(trackingId);

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);
		checkNotNull(credentialId);
		validateUUID(verificationCardId);

		// For now the ballot id comes aside the vote.
		final JsonNode voteWithBallotIdNode = objectMapper.readTree(voteWithBallotIdJson);
		final String ballotId = voteWithBallotIdNode.get("ballotId").asText();
		final String encryptedVerifiableVoteJson = voteWithBallotIdNode.get("encryptedVerifiableVote").toString();

		final EncryptedVerifiableVote encryptedVerifiableVote = deserializeEncryptedVerifiableVote(electionEventId, encryptedVerifiableVoteJson);

		final ContextIds contextIds = encryptedVerifiableVote.contextIds();
		checkArgument(electionEventId.equals(contextIds.electionEventId()),
				"The request election event id does not match the voter information election event id.");
		checkArgument(verificationCardSetId.equals(contextIds.verificationCardSetId()),
				"The request verification card set id does not match the confirmation key verification card set id.");
		checkArgument(verificationCardId.equals(contextIds.verificationCardId()),
				"The request verification card id does not match the confirmation key verification card id.");

		LOGGER.debug("Retrieving the short Choice Return Codes... [contextIds: {}]", contextIds);

		return new ChoiceReturnCodesResponsePayload(choiceReturnCodesService.retrieveShortChoiceReturnCodes(encryptedVerifiableVote, ballotId));
	}

	private EncryptedVerifiableVote deserializeEncryptedVerifiableVote(final String electionEventId, final String encryptedVerifiableVoteJson) {
		// Retrieve group data from database.
		final ElectionEventEntity electionEventEntity = electionEventService.retrieveElectionEventEntity(electionEventId);

		final JsonNode encryptionGroupNode;
		try {
			encryptionGroupNode = objectMapper.readTree(electionEventEntity.getEncryptionGroup());
		} catch (final IOException e) {
			throw new UncheckedIOException(String.format("Failed to deserialize encryption group node. [electionEventId: %s]", electionEventId), e);
		}
		// Deserialize it through cache.
		final GqGroup encryptionGroup = EncryptionGroupUtils.getEncryptionGroup(objectMapper, encryptionGroupNode);

		try {
			return objectMapper.reader()
					.withAttribute("group", encryptionGroup)
					.readValue(encryptedVerifiableVoteJson, EncryptedVerifiableVote.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Failed to deserialize encrypted verifiable vote.", e);
		}
	}

}
