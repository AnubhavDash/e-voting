/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.domain.service;

import javax.json.JsonObject;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.securedatamanager.config.commons.utils.JsonUtils;
import ch.post.it.evoting.securedatamanager.services.domain.model.generator.DataGeneratorResponse;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.electionevent.ElectionEventRepository;

/**
 * This implementation generates the ballot box data.
 */
@Service
@ConditionalOnProperty("role.isConfig")
public class BallotBoxDataGeneratorService {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotBoxDataGeneratorService.class);

	private final BallotBoxRepository ballotBoxRepository;
	private final ElectionEventRepository electionEventRepository;

	public BallotBoxDataGeneratorService(final BallotBoxRepository ballotBoxRepository,
			final ElectionEventRepository electionEventRepository) {
		this.ballotBoxRepository = ballotBoxRepository;
		this.electionEventRepository = electionEventRepository;
	}

	/**
	 * This method generates all the data for a ballot box.
	 *
	 * @param ballotBoxId     The identifier of the ballot box for which to generate the data.
	 * @param electionEventId The identifier of the election event to whom this ballot box belongs.
	 * @return a bean containing information about the result of the generation.
	 */
	public DataGeneratorResponse generate(final String ballotBoxId, final String electionEventId) {
		// some basic validation of the input
		final DataGeneratorResponse result = new DataGeneratorResponse();
		if (StringUtils.isEmpty(ballotBoxId)) {
			result.setSuccessful(false);
			return result;
		}

		final String ballotBoxAsJson = ballotBoxRepository.find(ballotBoxId);
		// simple check if exists data
		if (JsonConstants.EMPTY_OBJECT.equals(ballotBoxAsJson)) {
			result.setSuccessful(false);
			return result;
		}

		final JsonObject ballotBox = JsonUtils.getJsonObject(ballotBoxAsJson);
		final String ballotId = ballotBox.getJsonObject(JsonConstants.BALLOT).getString(JsonConstants.ID);

		// The election event is retrieved in order to check later some settings
		final String electionEventAsJson = electionEventRepository.find(electionEventId);
		if (JsonConstants.EMPTY_OBJECT.equals(electionEventAsJson)) {
			result.setSuccessful(false);
			return result;
		}

		return result;
	}

}
