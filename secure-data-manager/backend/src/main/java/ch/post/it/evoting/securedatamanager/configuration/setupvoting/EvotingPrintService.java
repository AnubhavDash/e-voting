/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.election.PrimesMappingTable;
import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.domain.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.domain.xmlns.evotingprint.VotingCardList;
import ch.post.it.evoting.securedatamanager.configuration.PrimesMappingTableService;

@Service
@ConditionalOnProperty("role.isConfig")
public class EvotingPrintService {

	private static final Logger LOGGER = LoggerFactory.getLogger(EvotingPrintService.class);

	private final VoterPrintingDataService voterPrintingDataService;
	private final PrimesMappingTableService primesMappingTableService;
	private final EvotingPrintFileRepository evotingPrintFileRepository;
	private final ContestConfigurationConfigService contestConfigurationConfigService;

	public EvotingPrintService(
			final VoterPrintingDataService voterPrintingDataService,
			final PrimesMappingTableService primesMappingTableService,
			final EvotingPrintFileRepository evotingPrintFileRepository,
			final ContestConfigurationConfigService contestConfigurationConfigService) {
		this.voterPrintingDataService = voterPrintingDataService;
		this.primesMappingTableService = primesMappingTableService;
		this.evotingPrintFileRepository = evotingPrintFileRepository;
		this.contestConfigurationConfigService = contestConfigurationConfigService;
	}

	/**
	 * Generates and persists the evoting-print file.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @throws NullPointerException      if the election event id is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	public void generate(final String electionEventId) {
		validateUUID(electionEventId);

		final Configuration configuration = contestConfigurationConfigService.load(electionEventId);
		final Map<String, PrimesMappingTable> primesMappingTableMap = primesMappingTableService.loadAll(electionEventId);

		final List<VoterPrintingData> printingDataLines = voterPrintingDataService.loadAll(electionEventId);

		final VotingCardList votingCardList = EvotingPrintMapper.toVotingCardList(configuration, printingDataLines, primesMappingTableMap);

		evotingPrintFileRepository.save(electionEventId, votingCardList);

		LOGGER.info("The evoting-print file successfully generated. [electionEventId: {}]", electionEventId);
	}
}
