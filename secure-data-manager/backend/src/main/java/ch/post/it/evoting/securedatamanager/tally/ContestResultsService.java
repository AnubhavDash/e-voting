/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.util.Map;
import java.util.stream.Collectors;

import javax.json.JsonArray;
import javax.json.JsonObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.domain.tally.TallyComponentVotesPayload;
import ch.post.it.evoting.domain.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.domain.xmlns.evotingdecrypt.Results;
import ch.post.it.evoting.securedatamanager.config.commons.utils.JsonUtils;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;
import ch.post.it.evoting.securedatamanager.tally.mixoffline.TallyComponentVotesService;

@Service
@ConditionalOnProperty("role.isTally")
public class ContestResultsService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ContestResultsService.class);

	private final ContestConfigurationTallyService contestConfigurationTallyService;
	private final TallyComponentVotesService tallyComponentVotesService;
	private final BallotBoxRepository ballotBoxRepository;
	private final ContestResultsFileRepository contestResultsFileRepository;

	public ContestResultsService(final ContestConfigurationTallyService contestConfigurationTallyService,
			final TallyComponentVotesService tallyComponentVotesService,
			final BallotBoxRepository ballotBoxRepository,
			final ContestResultsFileRepository contestResultsFileRepository) {
		this.contestConfigurationTallyService = contestConfigurationTallyService;
		this.tallyComponentVotesService = tallyComponentVotesService;
		this.ballotBoxRepository = ballotBoxRepository;
		this.contestResultsFileRepository = contestResultsFileRepository;
	}

	/**
	 * Generates and persists the contest results tally file.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @throws NullPointerException      if the election event id is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public void generate(final String electionEventId) {
		validateUUID(electionEventId);

		final Configuration configuration = contestConfigurationTallyService.load(electionEventId);
		LOGGER.info("Configuration file loaded. [electionEventId: {}]", electionEventId);

		final Results results = ContestResultsMapper.toResults(configuration, getAuthorizationAliasToTallyComponentVotesPayloadMap(electionEventId));

		contestResultsFileRepository.save(electionEventId, results);

		LOGGER.info("Contest results file successfully generated. [electionEventId: {}]", electionEventId);
	}

	private Map<String, TallyComponentVotesPayload> getAuthorizationAliasToTallyComponentVotesPayloadMap(final String electionEventId) {
		final JsonArray ballotBoxesJsonArray = JsonUtils.getJsonObject(ballotBoxRepository.listByElectionEvent(electionEventId))
				.getJsonArray(JsonConstants.RESULT);

		record TallyComponentVotesTuple(String authorizationAlias, TallyComponentVotesPayload payload) {
		}

		return ballotBoxesJsonArray.stream()
				.map(ballotBoxJsonValue -> {
					final JsonObject ballotBoxJsonObject = (JsonObject) ballotBoxJsonValue;
					final String ballotId = ballotBoxJsonObject.getJsonObject(JsonConstants.BALLOT).getString(JsonConstants.ID);
					final String ballotBoxId = ballotBoxJsonObject.getString(JsonConstants.ID);
					final String ballotBoxAlias = ballotBoxJsonObject.getString(JsonConstants.ALIAS);

					return new TallyComponentVotesTuple(ballotBoxAlias, tallyComponentVotesService.load(electionEventId, ballotId, ballotBoxId));
				}).collect(Collectors.toMap(TallyComponentVotesTuple::authorizationAlias, TallyComponentVotesTuple::payload));
	}
}
