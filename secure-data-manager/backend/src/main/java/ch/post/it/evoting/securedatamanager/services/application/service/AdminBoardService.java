/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.application.service;

import java.util.List;

import javax.json.JsonArray;
import javax.json.JsonObject;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.commons.JsonUtils;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.domain.model.status.Status;
import ch.post.it.evoting.securedatamanager.services.domain.model.status.SynchronizeStatus;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;
import ch.post.it.evoting.securedatamanager.services.infrastructure.administrationauthority.AdministrationAuthorityRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.service.ConfigurationEntityStatusService;

@Service
public class AdminBoardService {

	private static final Logger LOGGER = LoggerFactory.getLogger(AdminBoardService.class);

	private final PathResolver pathResolver;
	private final ConfigurationEntityStatusService configurationEntityStatusService;
	private final AdministrationAuthorityRepository administrationAuthorityRepository;

	public AdminBoardService(
			final PathResolver pathResolver,
			final ConfigurationEntityStatusService configurationEntityStatusService,
			final AdministrationAuthorityRepository administrationAuthorityRepository) {
		this.pathResolver = pathResolver;
		this.configurationEntityStatusService = configurationEntityStatusService;
		this.administrationAuthorityRepository = administrationAuthorityRepository;
	}

	/**
	 * Gets the admin boards.
	 *
	 * @return the admin boards
	 */
	public String getAdminBoards() {
		return administrationAuthorityRepository.list();
	}

	/**
	 * Constitutes the Admin board.
	 * <p>
	 * The passwords are hashed and saved in an AdminBoardHashesPayload.
	 *
	 * @param electionEventId     the election event id.
	 * @param adminBoardId        the admin board id.
	 * @param adminBoardPasswords the admin board passwords.
	 */
	@Transactional
	public void constitute(final String electionEventId, final String adminBoardId, final List<char[]> adminBoardPasswords)
			throws ResourceNotFoundException {
		LOGGER.debug("Constituting Admin board... [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);

		final JsonObject administrationAuthority = getAdminBoardJsonObject(adminBoardId);
		final int minimumThreshold = Integer.parseInt(administrationAuthority.getString(Constants.MINIMUM_THRESHOLD));
		final JsonArray administrationBoardMembers = administrationAuthority.getJsonArray(Constants.ADMINISTRATION_BOARD_LABEL);
		final int numberOfMembers = administrationBoardMembers.size();

		configurationEntityStatusService.updateWithSynchronizedStatus(Status.CONSTITUTED.name(), adminBoardId, administrationAuthorityRepository,
				SynchronizeStatus.PENDING);

		LOGGER.info("Threshold {}, numberOfMembers {}", minimumThreshold, numberOfMembers);

		LOGGER.info("Admin board constituted. [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);
	}

	/**
	 * Activates the Admin board.
	 * <p>
	 * The passwords are hashed and compared to the ones saved in a AdminBoardHashesPayload. The number of provided passwords must be greater than or
	 * equal to the threshold.
	 *
	 * @param electionEventId     the election event id.
	 * @param adminBoardId        the admin board id.
	 * @param adminBoardPasswords the admin board passwords.
	 */
	public void activate(final String electionEventId, final String adminBoardId, final List<char[]> adminBoardPasswords) {
		LOGGER.debug("Activating Admin board... [electionEventId: {}, adminBoardId: {}]", electionEventId, adminBoardId);

	}

	/**
	 * Gets the admin board json object.
	 *
	 * @param adminBoardId the admin board id
	 * @return the admin board json object
	 * @throws ResourceNotFoundException the resource not found exception
	 */
	private JsonObject getAdminBoardJsonObject(final String adminBoardId) throws ResourceNotFoundException {

		// get number of members, threshold
		final String administrationAuthorityJSON = administrationAuthorityRepository.find(adminBoardId);

		if (StringUtils.isEmpty(administrationAuthorityJSON) || JsonConstants.EMPTY_OBJECT.equals(administrationAuthorityJSON)) {
			throw new ResourceNotFoundException("Administration Authority not found");
		}

		return JsonUtils.getJsonObject(administrationAuthorityJSON);
	}
}
