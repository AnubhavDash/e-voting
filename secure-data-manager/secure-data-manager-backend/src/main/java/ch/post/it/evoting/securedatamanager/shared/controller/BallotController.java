/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.controller;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.securedatamanager.shared.repository.BallotRepository;

/**
 * Endpoint for managing ballot information.
 */
@RestController
@RequestMapping("/sdm-backend/ballots")
public class BallotController {

	private final BallotRepository ballotRepository;

	public BallotController(final BallotRepository ballotRepository) {
		this.ballotRepository = ballotRepository;
	}

	/**
	 * Returns a list of ballots identified by an election event identifier.
	 *
	 * @param electionEventId the election event id. Must be non-null and valid UUID.
	 * @return list of ballots identified by an election event identifier.
	 * @throws NullPointerException      if the election event id is null.
	 * @throws FailedValidationException if the election event id is not a valid UUID.
	 */
	@GetMapping(value = "/electionevent/{electionEventId}", produces = "application/json")
	@ResponseBody
	public String getBallots(
			@PathVariable
			final String electionEventId) {

		validateUUID(electionEventId);

		return ballotRepository.listByElectionEvent(electionEventId);
	}
}
