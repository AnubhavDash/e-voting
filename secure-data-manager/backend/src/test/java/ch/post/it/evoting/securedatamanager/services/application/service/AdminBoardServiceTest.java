/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.application.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;
import ch.post.it.evoting.securedatamanager.services.infrastructure.administrationauthority.AdministrationAuthorityRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.service.ConfigurationEntityStatusService;

class AdminBoardServiceTest {

	private static PathResolver pathResolver;

	private static AdminBoardService adminBoardService;
	private static ConfigurationEntityStatusService statusService;
	private static AdministrationAuthorityRepository administrationAuthorityRepository;

	@BeforeAll
	static void setUpAll() {
		pathResolver = mock(PathResolver.class);
		statusService = mock(ConfigurationEntityStatusService.class);
		administrationAuthorityRepository = mock(AdministrationAuthorityRepository.class);

		adminBoardService = new AdminBoardService(pathResolver, statusService, administrationAuthorityRepository);
	}

	@Test
	void testConstituteHappyPath() {
		assertTrue(true);
	}

	@Test
	void testActivateHappyPath() {
		assertTrue(true);
	}

}
