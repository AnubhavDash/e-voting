/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.shared.service.AdminBoardService;

/**
 * The admin board end-point.
 */
@RestController
@RequestMapping("/sdm-backend/adminboard-management")
public class AdminBoardController {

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
	public String getAdminBoards() {
		return adminBoardService.getAdminBoards();
	}

}
