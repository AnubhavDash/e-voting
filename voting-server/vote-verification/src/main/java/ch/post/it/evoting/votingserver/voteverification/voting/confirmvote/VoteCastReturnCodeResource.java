/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.confirmvote;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;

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
import ch.post.it.evoting.domain.voting.confirmvote.ConfirmationKey;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.voteverification.domain.model.electioncontext.ElectionEventEntity;
import ch.post.it.evoting.votingserver.voteverification.service.ElectionEventService;

import jakarta.validation.constraints.NotNull;

/**
 * Web service for retrieving the short Vote Cast Return Code (in collaboration with the control components).
 */
@Stateless
@Path("/castcodes")
public class VoteCastReturnCodeResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoteCastReturnCodeResource.class);

	private final ObjectMapper objectMapper;
	private final TrackIdInstance tackIdInstance;
	private final ElectionEventService electionEventService;
	private final VoteCastReturnCodeService voteCastReturnCodeService;

	@Inject
	public VoteCastReturnCodeResource(
			final ObjectMapper objectMapper,
			final TrackIdInstance trackIdInstance,
			final ElectionEventService electionEventService,
			final VoteCastReturnCodeService voteCastReturnCodeService) {
		this.objectMapper = objectMapper;
		this.tackIdInstance = trackIdInstance;
		this.electionEventService = electionEventService;
		this.voteCastReturnCodeService = voteCastReturnCodeService;
	}

	/**
	 * Retrieves the short Vote Cast Return Code for a given election event id and voting card id using a Confirmation Key.
	 *
	 * @param trackingId          the track id to be used for logging purposes.
	 * @param electionEventId     the election event identifier.
	 * @param votingCardId        the voting card identifier.
	 * @param confirmationKeyJson the confirmation key json.
	 * @return the short Vote Cast Return Code.
	 */
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Path("/electionevent/{electionEventId}/votingcard/{votingCardId}")
	public String retrieveShortVoteCastCode(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_VOTING_CARD_ID)
			final String votingCardId,
			@NotNull
			final String confirmationKeyJson) throws ResourceNotFoundException {

		// Set the track id to be logged.
		tackIdInstance.setTrackId(trackingId);

		validateUUID(electionEventId);
		validateUUID(votingCardId);

		final ConfirmationKey confirmationKey = deserializeConfirmationKey(electionEventId, confirmationKeyJson);

		final ContextIds contextIds = confirmationKey.contextIds();
		checkArgument(electionEventId.equals(contextIds.electionEventId()),
				"The request election event id does not match the confirmation key election event id.");

		LOGGER.debug("Retrieving Short Vote Cast Code... [contextIds: {}]", contextIds);

		return voteCastReturnCodeService.retrieveShortVoteCastCode(confirmationKey);
	}

	private ConfirmationKey deserializeConfirmationKey(final String electionEventId, final String confirmationKeyJson) {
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
					.readValue(confirmationKeyJson, ConfirmationKey.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Failed to deserialize confirmation key.", e);
		}
	}

}
