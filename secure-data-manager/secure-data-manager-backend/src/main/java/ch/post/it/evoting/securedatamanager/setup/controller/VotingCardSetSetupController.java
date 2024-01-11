/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.controller;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.setup.domain.VotingCardSetsData;
import ch.post.it.evoting.securedatamanager.setup.service.VotingCardSetPrecomputationService;
import ch.post.it.evoting.securedatamanager.setup.service.VotingCardSetSignService;
import ch.post.it.evoting.securedatamanager.shared.service.IdleStatusService;


/**
 * The voting card set end-point for the offline SDM.
 */
@RestController
@RequestMapping("/sdm-backend/setup/votingcardsets")
@ConditionalOnProperty("role.isSetup")
public class VotingCardSetSetupController {

	private static final Logger LOGGER = LoggerFactory.getLogger(VotingCardSetSetupController.class);

	private final IdleStatusService idleStatusService;
	private final VotingCardSetSignService votingCardSetSignService;
	private final VotingCardSetPrecomputationService votingCardSetPrecomputationService;

	public VotingCardSetSetupController(
			final IdleStatusService idleStatusService,
			final VotingCardSetSignService votingCardSetSignService,
			final VotingCardSetPrecomputationService votingCardSetPrecomputationService) {
		this.idleStatusService = idleStatusService;
		this.votingCardSetSignService = votingCardSetSignService;
		this.votingCardSetPrecomputationService = votingCardSetPrecomputationService;
	}

	/**
	 * Pre-computes the voting card sets.
	 *
	 * @param electionEventId the election event id.
	 */
	@PutMapping(value = "/electionevent/{electionEventId}/precompute", consumes = "application/json")
	public void setVotingCardSetStatusPrecomputed(
			@PathVariable
			final String electionEventId,
			@RequestBody
			final VotingCardSetsData votingCardSetsData) {

		validateUUID(electionEventId);
		checkNotNull(votingCardSetsData);

		LOGGER.info("Received request to pre-compute the voting card sets. [electionEventId: {}]", electionEventId);

		final String lockId = electionEventId + "-precompute";
		if (!idleStatusService.getIdLock(lockId)) {
			LOGGER.info("The voting card sets pre-computation is already processing, doing nothing. [electionEventId: {}]", electionEventId);
			return;
		}

		try {
			votingCardSetPrecomputationService.precomputeVotingCardSets(electionEventId, votingCardSetsData.adminBoardId());
		} finally {
			idleStatusService.freeIdLock(lockId);
		}

		LOGGER.info("Successfully pre-computed the voting card sets. [electionEventId: {}]", electionEventId);
	}

	/**
	 * Changes the status of a list of voting card sets by performing the sign operation. The HTTP call uses a PUT request to the election event
	 * endpoint. If the requested status cannot be transitioned to computing from the current one, the call will fail.
	 *
	 * @param electionEventId the election event id.
	 */
	@PutMapping(value = "/electionevent/{electionEventId}/sign", produces = "application/json")
	public void setVotingCardSetsStatusSigned(
			@PathVariable
			final String electionEventId) {
		validateUUID(electionEventId);

		LOGGER.debug("Received request to sign the voting card sets. [electionEventId: {}]", electionEventId);

		final String lockId = electionEventId + "-sign";
		if (!idleStatusService.getIdLock(lockId)) {
			LOGGER.info("The voting card sets signing is already processing, doing nothing. [electionEventId: {}]", electionEventId);
			return;
		}

		try {
			votingCardSetSignService.sign(electionEventId);
		} finally {
			idleStatusService.freeIdLock(lockId);
		}

		LOGGER.info("Successfully signed the voting card sets. [electionEventId: {}]", electionEventId);
	}
}
