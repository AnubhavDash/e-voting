/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.process.preconfigure;

import static ch.post.it.evoting.securedatamanager.shared.Constants.CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED;
import static ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowStep.PRE_CONFIGURE;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.securedatamanager.setup.process.CantonConfigConfigFileRepository;
import ch.post.it.evoting.securedatamanager.shared.process.summary.ConfigurationSummary;
import ch.post.it.evoting.securedatamanager.shared.process.summary.SummaryService;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowStepRunner;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowTask;

@Service
@ConditionalOnProperty("role.isSetup")
public class PreConfigureService {

	private static final Logger LOGGER = LoggerFactory.getLogger(PreConfigureService.class);

	private final SummaryService summaryService;
	private final PreConfigureRepository preConfigureRepository;
	private final ElectionEventConfigService electionEventConfigService;
	private final WorkflowStepRunner workflowStepRunner;
	private final CantonConfigConfigFileRepository cantonConfigConfigFileRepository;

	public PreConfigureService(
			final SummaryService summaryService,
			final PreConfigureRepository preConfigureRepository,
			final ElectionEventConfigService electionEventConfigService,
			final WorkflowStepRunner workflowStepRunner,
			final CantonConfigConfigFileRepository cantonConfigConfigFileRepository) {
		this.summaryService = summaryService;
		this.preConfigureRepository = preConfigureRepository;
		this.electionEventConfigService = electionEventConfigService;
		this.workflowStepRunner = workflowStepRunner;
		this.cantonConfigConfigFileRepository = cantonConfigConfigFileRepository;
	}

	/**
	 * Reads the configuration anonymized XML file.
	 *
	 * @return the serialized ConfigurationSummary object.
	 */
	public ConfigurationSummary getConfigurationSummary() {
		return summaryService.getConfigurationSummary();
	}

	/**
	 * Implements the preconfigure process:
	 * <ul>
	 *     <li>creates the election_config.json file,</li>
	 *     <li>loads the database from the election_config,</li>
	 *     <li>creates the election event.</li>
	 * </ul>
	 */
	public void preConfigureElectionEvent() {
		LOGGER.debug("Preconfiguring the election event...");

		final WorkflowTask workflowTask = new WorkflowTask(
				this::performPreconfigure,
				() -> LOGGER.info("Preconfigure of election event successful."),
				throwable -> LOGGER.error("Preconfigure of election event failed.", throwable)
		);

		workflowStepRunner.run(PRE_CONFIGURE, workflowTask);
	}

	/**
	 * Uploads the configuration of the election event.
	 *
	 * @param configurationFileInputStream the configuration stream of the election event.
	 * @param filename                     the configuration file name.
	 */
	public void uploadConfiguration(final InputStream configurationFileInputStream, final String filename) {
		LOGGER.debug("Uploading the configuration of the election event...");
		checkNotNull(filename);
		checkArgument(CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED.equals(filename),
				"The wrong file has been uploaded. [expectedFile: %s, uploadedFile: %s]", CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED, filename);

		cantonConfigConfigFileRepository.savePreConfiguration(configurationFileInputStream);

		LOGGER.info("The configuration of the election event has been uploaded.");
	}

	private void performPreconfigure() {
		final String electionEventId;
		try {
			LOGGER.debug("Creating the elections_config file...");
			electionEventId = preConfigureRepository.createElectionsConfig();
			LOGGER.info("Successfully created the elections_config. [electionEventId: {}]", electionEventId);

			LOGGER.debug("Reading and saving configuration from elections_config file...");
			preConfigureRepository.loadElectionEventInDatabase();
			LOGGER.info("Successfully saved the elections_config. [electionEventId: {}]", electionEventId);
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}

		LOGGER.debug("Creating the election event...");
		electionEventConfigService.create(electionEventId);
		LOGGER.info("Successfully created the election event. [electionEventId: {}]", electionEventId);
	}

}
