/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.validations.EncryptionParametersSeedValidation.validateSeed;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.securedatamanager.setup.process.preconfigure.PrimesMappingTableEntrySubsetBuilder;
import ch.post.it.evoting.securedatamanager.shared.process.EvotingConfigService;
import ch.post.it.evoting.securedatamanager.shared.process.VotingCardSetRepository;

@Service
@ConditionalOnProperty("role.isSetup")
public class GenSetupDataService {

	private final EvotingConfigService evotingConfigService;
	private final GenSetupDataAlgorithm genSetupDataAlgorithm;
	private final VotingCardSetRepository votingCardSetRepository;

	public GenSetupDataService(
			final EvotingConfigService evotingConfigService,
			final GenSetupDataAlgorithm genSetupDataAlgorithm,
			final VotingCardSetRepository votingCardSetRepository) {
		this.evotingConfigService = evotingConfigService;
		this.genSetupDataAlgorithm = genSetupDataAlgorithm;
		this.votingCardSetRepository = votingCardSetRepository;
	}

	/**
	 * Invokes the GenSetupData algorithm.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @param seed            the encryption parameters seed. Must be non-null and a valid seed.
	 */
	public GenSetupDataOutput genSetupData(final String electionEventId, final String seed) {
		validateUUID(electionEventId);
		validateSeed(seed);

		final ImmutableList<String> votingCardSetIds = votingCardSetRepository.findAllVotingCardSetIds(electionEventId);
		final Configuration configuration = evotingConfigService.load();

		final Map<String, ImmutableList<PrimesMappingTableEntrySubset>> optionsInformationPerVerificationCardSetId = votingCardSetIds.stream()
				.parallel()
				.collect(Collectors.toUnmodifiableMap(
						votingCardSetRepository::getVerificationCardSetId,
						votingCardSetId -> {
							final ImmutableList<String> domainsOfInfluence = votingCardSetRepository.getVotingCardSetDomainsOfInfluence(
									votingCardSetId);
							return PrimesMappingTableEntrySubsetBuilder.create(configuration, domainsOfInfluence);
						}));

		final GenSetupDataContext genSetupDataContext = new GenSetupDataContext(optionsInformationPerVerificationCardSetId);
		return genSetupDataAlgorithm.genSetupData(genSetupDataContext, seed);
	}
}
