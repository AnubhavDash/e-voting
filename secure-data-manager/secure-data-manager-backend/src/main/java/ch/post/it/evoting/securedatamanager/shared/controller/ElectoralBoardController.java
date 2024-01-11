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

import ch.post.it.evoting.securedatamanager.shared.repository.ElectoralBoardRepository;

/**
 * The REST endpoint for accessing electoral board data.
 */
@RestController
@RequestMapping("/sdm-backend/electoralboard-management")
public class ElectoralBoardController {
	private final ElectoralBoardRepository electoralBoardRepository;

	public ElectoralBoardController(final ElectoralBoardRepository electoralBoardRepository) {
		this.electoralBoardRepository = electoralBoardRepository;
	}

	/**
	 * Returns a list of electoral boards identified by an election event identifier.
	 *
	 * @param electionEventId the election event id.
	 * @return a list of electoral boards belong to an election event.
	 */
	@GetMapping(value = "electionevents/{electionEventId}/electoralboards", produces = "application/json")
	@ResponseBody
	public String getElectoralBoards(
			@PathVariable
			final String electionEventId) {

		validateUUID(electionEventId);

		return electoralBoardRepository.listByElectionEvent(electionEventId);
	}
}
