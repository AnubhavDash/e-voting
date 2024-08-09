/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.collectverifierdata;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.google.common.base.Preconditions;

import ch.post.it.evoting.evotinglibraries.domain.tally.TallyComponentVotesPayload;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.evotinglibraries.xml.mapper.ResultDeliveryMapper;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.AuthorizationType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingdecrypt.Results;
import ch.post.it.evoting.securedatamanager.shared.process.EvotingConfigService;

@Service
@ConditionalOnProperty("role.isTally")
public class TallyComponentDecryptService {

	private static final Logger LOGGER = LoggerFactory.getLogger(TallyComponentDecryptService.class);

	private final EvotingConfigService evotingConfigService;

	public TallyComponentDecryptService(final EvotingConfigService evotingConfigService) {
		this.evotingConfigService = evotingConfigService;
	}

	/**
	 * Generates and persists the tally component decrypt file.
	 *
	 * @param electionEventId                                   the election event id. Must be non-null and a valid UUID.
	 * @param authorizationToTallyComponentVotesPayloadInputMap the map of configuration authorizations to corresponding tally component votes payload
	 *                                                          to be included in the decrypt file. Must be non-null and not contain any null entry.
	 * @throws NullPointerException      if any input is null or if {@code authorizationToTallyComponentVotesPayloadInputMap} contains a null entry,
	 *                                   key or value.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public Results generate(final String electionEventId,
			final Map<AuthorizationType, TallyComponentVotesPayload> authorizationToTallyComponentVotesPayloadInputMap) {
		validateUUID(electionEventId);
		checkNotNull(authorizationToTallyComponentVotesPayloadInputMap);
		authorizationToTallyComponentVotesPayloadInputMap.entrySet().stream().parallel().forEach(Preconditions::checkNotNull);
		authorizationToTallyComponentVotesPayloadInputMap.keySet().stream().parallel().forEach(Preconditions::checkNotNull);
		authorizationToTallyComponentVotesPayloadInputMap.values().stream().parallel().forEach(Preconditions::checkNotNull);
		final Map<AuthorizationType, TallyComponentVotesPayload> authorizationToTallyComponentVotesPayloadMap = Map.copyOf(
				authorizationToTallyComponentVotesPayloadInputMap);

		LOGGER.debug("Generating tally component decrypt file... [electionEventId: {}]", electionEventId);

		final Configuration configuration = evotingConfigService.load();

		final Map<String, TallyComponentVotesPayload> authorizationNameToTallyComponentVotesPayloadMap = authorizationToTallyComponentVotesPayloadMap
				.entrySet()
				.stream().parallel()
				.collect(Collectors.toUnmodifiableMap(entry -> entry.getKey().getAuthorizationName(), Map.Entry::getValue));

		final Results results = ResultDeliveryMapper.toResults(configuration, authorizationNameToTallyComponentVotesPayloadMap);

		LOGGER.info("Tally component decrypt file successfully generated. [electionEventId: {}]", electionEventId);

		return results;
	}

}
