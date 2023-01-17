/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.application.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.securedatamanager.config.commons.utils.JsonUtils;
import ch.post.it.evoting.securedatamanager.services.application.exception.DatabaseException;
import ch.post.it.evoting.securedatamanager.services.domain.model.status.SynchronizeStatus;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballot.BallotRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballot.BallotUploadRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballottext.BallotTextRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.electionevent.ElectionEventRepository;

/**
 * Service responsible for uploading ballots and ballot texts
 */
@Service
public class BallotUploadService {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotUploadService.class);

	private static final String NULL_ELECTION_EVENT_ID = "";

	private static final String BALLOT_ID_FIELD = "ballot.id";

	@Autowired
	private ElectionEventRepository electionEventRepository;

	@Autowired
	private BallotRepository ballotRepository;

	@Autowired
	private BallotTextRepository ballotTextRepository;

	@Autowired
	private BallotUploadRepository ballotUploadRepository;

	/**
	 * Uploads the available ballots and ballot texts to the voter portal.
	 */
	public void uploadSynchronizableBallots(final String eeid) {

		// Get the synchronizable ballots
		final Map<String, Object> ballotParams = new HashMap<>();
		ballotParams.put(JsonConstants.STATUS, BallotBoxStatus.UPDATED.name());
		ballotParams.put(JsonConstants.SYNCHRONIZED, SynchronizeStatus.PENDING.getIsSynchronized().toString());
		if (!NULL_ELECTION_EVENT_ID.equals(eeid)) {
			ballotParams.put(JsonConstants.ELECTION_EVENT_DOT_ID, eeid);
		}
		final String ballotDocuments = ballotRepository.list(ballotParams);

		// Upload each ballot and its ballotTexts, then update status.
		final JsonArray ballotsJson = JsonUtils.getJsonObject(ballotDocuments).getJsonArray(JsonConstants.RESULT);
		for (int i = 0; i < ballotsJson.size(); i++) {

			final JsonObject ballotJson = ballotsJson.getJsonObject(i);
			final String electionEventId = ballotJson.getJsonObject(JsonConstants.ELECTION_EVENT).getString(JsonConstants.ID);
			final String ballotId = ballotJson.getString(JsonConstants.ID);

			final String ballotTextsString = ballotTextRepository.list(Collections.singletonMap(JsonConstants.BALLOT_ID, ballotId));
			final JsonArray ballotTexts = JsonUtils.getJsonObject(ballotTextsString).getJsonArray(JsonConstants.RESULT);

			final JsonObject jsonBallot = Json.createObjectBuilder()
					.add(JsonConstants.BALLOT, ballotJson.toString())
					.add(JsonConstants.BALLOTTEXT, ballotTexts.toString())
					.build();

			final boolean result = ballotUploadRepository.uploadBallot(jsonBallot, electionEventId, ballotId);

			// Update status
			final JsonObjectBuilder jsonObjectBuilder = Json.createObjectBuilder();
			if (result) {
				LOGGER.info("Ballot and ballot texts uploaded. [electionEventId: {}, ballotId: {}]", electionEventId, ballotId);
				jsonObjectBuilder.add(JsonConstants.ID, ballotId);
				jsonObjectBuilder.add(JsonConstants.SYNCHRONIZED, SynchronizeStatus.SYNCHRONIZED.getIsSynchronized().toString());
				jsonObjectBuilder.add(JsonConstants.DETAILS, SynchronizeStatus.SYNCHRONIZED.getStatus());
			} else {
				LOGGER.error("An error occurred while uploading the ballot and ballotTexts");
				jsonObjectBuilder.add(JsonConstants.ID, ballotId);
				jsonObjectBuilder.add(JsonConstants.DETAILS, SynchronizeStatus.FAILED.getStatus());
			}

			try {
				ballotRepository.update(jsonObjectBuilder.build().toString());
			} catch (final DatabaseException ex) {
				LOGGER.error("An error occurred while updating the signed ballot", ex);
			}
		}
	}
}
