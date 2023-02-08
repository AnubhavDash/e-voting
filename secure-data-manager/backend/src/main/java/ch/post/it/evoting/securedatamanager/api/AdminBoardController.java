/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.api;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.application.service.AdminBoardService;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;

/**
 * The admin board end-point.
 */
@RestController
@RequestMapping("/sdm-backend/adminboard-management")
@Api(value = "Administration Board REST API")
public class AdminBoardController {

	private static final Logger LOGGER = LoggerFactory.getLogger(AdminBoardController.class);

	private final AdminBoardService adminBoardService;

	public AdminBoardController(final AdminBoardService adminBoardService) {
		this.adminBoardService = adminBoardService;
	}

	/**
	 * Lists all admin boards.
	 *
	 * @return The list of admin boards as String.
	 */
	@GetMapping(value = "adminboards", produces = "application/json")
	@ResponseBody
	@ApiOperation(value = "List administration boards", response = String.class, notes = "Service to retrieve the list of administration boards.")
	public String getAdminBoards() {
		return adminBoardService.getAdminBoards();
	}

	/**
	 * Constitutes the adminBoards.
	 *
	 * @param electionEventId     the election event id.
	 * @param adminBoardId        the admin board authority id.
	 * @param adminBoardPasswords the list of members' password.
	 */
	@PostMapping(value = "electionevents/{electionEventId}/adminboards/{adminBoardId}")
	@ResponseStatus(HttpStatus.CREATED)
	public void constitute(
			@ApiParam(value = "String", required = true)
			@PathVariable
			final String electionEventId,
			@ApiParam(value = "String", required = true)
			@PathVariable
			final String adminBoardId,
			@ApiParam(value = "adminBoardPasswords", required = true)
			@RequestBody
			final List<char[]> adminBoardPasswords) throws ResourceNotFoundException {
		LOGGER.debug("Constituting Admin board... [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);

		validateUUID(adminBoardId);
		adminBoardService.constitute(electionEventId, adminBoardId, adminBoardPasswords);

		LOGGER.debug("Admin board constituted. [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);
	}

	/**
	 * Activates the adminBoards.
	 */
	@PutMapping(value = "electionevents/{electionEventId}/adminboards/{adminBoardId}")
	@ResponseStatus(HttpStatus.OK)
	public void activate(
			@ApiParam(value = "String", required = true)
			@PathVariable
			final String electionEventId,
			@ApiParam(value = "String", required = true)
			@PathVariable
			final String adminBoardId,
			@ApiParam(value = "adminBoardPasswords", required = true)
			@RequestBody
			final List<char[]> adminBoardPasswords) {
		LOGGER.debug("Activating Admin board... [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);

		validateUUID(adminBoardId);
		adminBoardService.activate(electionEventId, adminBoardId, adminBoardPasswords);

		LOGGER.debug("Admin board activated. [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);
	}

}
