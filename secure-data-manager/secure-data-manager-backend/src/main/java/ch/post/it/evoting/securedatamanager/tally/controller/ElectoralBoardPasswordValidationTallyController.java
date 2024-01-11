/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.controller;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.tally.service.ElectoralBoardTallyService;

/**
 * The REST endpoint for accessing electoral board data in Tally phase.
 */
@RestController
@RequestMapping("/sdm-backend/electoralboardpasswords")
@ConditionalOnProperty("role.isTally")
public class ElectoralBoardPasswordValidationTallyController {
	private final ElectoralBoardTallyService electoralBoardTallyService;

	public ElectoralBoardPasswordValidationTallyController(final ElectoralBoardTallyService electoralBoardTallyService) {
		this.electoralBoardTallyService = electoralBoardTallyService;
	}

	/**
	 * Validates an electoral board member's password against its persisted hash.
	 *
	 * @param electionEventId        the election event id.
	 * @param electoralBoardId       the electoral board id.
	 * @param memberIndex            the index of the member in the member list.
	 * @param electoralBoardPassword the member's password.
	 */
	@PutMapping(value = "electionevents/{electionEventId}/electoralboards/{electoralBoardId}")
	public ResponseEntity<Void> validatePassword(
			@PathVariable
			final String electionEventId,
			@PathVariable
			final String electoralBoardId,
			@RequestParam
			final int memberIndex,
			@RequestBody
			final char[] electoralBoardPassword) {

		validateUUID(electionEventId);
		validateUUID(electoralBoardId);
		checkNotNull(electoralBoardPassword);

		if (electoralBoardTallyService.verifyElectoralBoardMemberPassword(electionEventId, memberIndex, electoralBoardPassword)) {
			return new ResponseEntity<>(HttpStatus.OK);
		}

		return new ResponseEntity<>(HttpStatus.PRECONDITION_FAILED);
	}
}
