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

import ch.post.it.evoting.securedatamanager.tally.service.AdminBoardTallyService;

@RestController
@RequestMapping("/sdm-backend/tally/adminboardpasswords")
@ConditionalOnProperty("role.isTally")
public class AdminBoardPasswordValidationTallyController {
	private final AdminBoardTallyService adminBoardTallyService;

	public AdminBoardPasswordValidationTallyController(final AdminBoardTallyService adminBoardTallyService) {
		this.adminBoardTallyService = adminBoardTallyService;
	}

	/**
	 * Validates an admin board member's password against its persisted hash.
	 *
	 * @param adminBoardId       the admin board id.
	 * @param memberIndex        the index of the member in the member list.
	 * @param adminBoardPassword the member's password.
	 */
	@PutMapping(value = "adminboards/{adminBoardId}")
	public ResponseEntity<Void> validatePassword(
			@PathVariable
			final String adminBoardId,
			@RequestParam
			final int memberIndex,
			@RequestBody
			final char[] adminBoardPassword) {

		validateUUID(adminBoardId);
		checkNotNull(adminBoardPassword);

		if (adminBoardTallyService.verifyAdminBoardMemberPassword(adminBoardId, memberIndex, adminBoardPassword)) {
			return new ResponseEntity<>(HttpStatus.OK);
		}

		return new ResponseEntity<>(HttpStatus.PRECONDITION_FAILED);
	}
}
