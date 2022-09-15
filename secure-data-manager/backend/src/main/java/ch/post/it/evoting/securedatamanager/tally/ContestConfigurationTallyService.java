/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.securedatamanager.evotingconfig.Configuration;

@Service
@ConditionalOnProperty("role.isTally")
public class ContestConfigurationTallyService {

	private final ContestConfigurationTallyFileRepository contestConfigurationTallyFileRepository;

	public ContestConfigurationTallyService(final ContestConfigurationTallyFileRepository contestConfigurationTallyFileRepository) {
		this.contestConfigurationTallyFileRepository = contestConfigurationTallyFileRepository;
	}

	/**
	 * Loads the contest configuration for the given election event id.
	 * <p>
	 * The result of this method is cached.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @return the contest configuration.
	 * @throws NullPointerException      if the election event id is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	@Cacheable("contestsConfigurationsTally")
	public Configuration load(final String electionEventId) {
		validateUUID(electionEventId);

		return contestConfigurationTallyFileRepository.load(electionEventId)
				.orElseThrow(() -> new IllegalStateException(
						String.format("Could not find the requested contest configuration file. [electionEventId: %s]", electionEventId)));
	}
}
