/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.controller;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.setup.repository.PreconfigurationRepository;
import ch.post.it.evoting.securedatamanager.shared.service.IdleStatusService;

/**
 * The election event end-point.
 */
@RestController
@RequestMapping("/sdm-backend/preconfiguration")
@ConditionalOnProperty("role.isSetup")
public class PreconfigurationController {

	private static final Logger LOGGER = LoggerFactory.getLogger(PreconfigurationController.class);

	private final PreconfigurationRepository preconfigurationRepository;
	private final IdleStatusService idleStatusService;

	public PreconfigurationController(
			final PreconfigurationRepository preconfigurationRepository,
			final IdleStatusService idleStatusService) {
		this.preconfigurationRepository = preconfigurationRepository;
		this.idleStatusService = idleStatusService;
	}

	@PostMapping(produces = "application/json")
	@ResponseStatus(value = HttpStatus.CREATED)
	public String createElectionEvent() throws IOException {

		final String lockId = "preconfiguration";
		if (!idleStatusService.getIdLock(lockId)) {
			LOGGER.warn("The election preconfiguration is already processing, doing nothing.");
			return "";
		}

		final String electionsConfig;
		try {
			final String electionEventId = preconfigurationRepository.createElectionsConfig();
			LOGGER.info("Successfully created the elections_config. [electionEventId: {}]", electionEventId);

			LOGGER.debug("Reading configuration from file...");
			electionsConfig = preconfigurationRepository.readFromFileAndSave();
		} finally {
			idleStatusService.freeIdLock(lockId);
		}

		return electionsConfig;
	}
}
