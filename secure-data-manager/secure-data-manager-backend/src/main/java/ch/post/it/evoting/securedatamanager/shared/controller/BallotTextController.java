/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.controller;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;

import java.util.HashMap;
import java.util.Map;

import jakarta.json.JsonObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.securedatamanager.shared.repository.BallotTextRepository;
import ch.post.it.evoting.securedatamanager.shared.service.JsonUtils;

/**
 * Endpoint for managing ballot texts
 */
@RestController
@RequestMapping("/sdm-backend/ballottexts")
public class BallotTextController {

	@Autowired
	private BallotTextRepository ballotTextRepository;

	/**
	 * Returns an ballot text identified by its id.
	 *
	 * @param electionEventId the election event id.
	 * @param ballotId        ballot id.
	 * @return An election event identified by its id.
	 */
	@GetMapping(value = "/electionevent/{electionEventId}/ballottext/{ballotId}", produces = "application/json")
	@ResponseBody
	public ResponseEntity<String> getBallotTexts(
			@PathVariable
			final String electionEventId,
			@PathVariable
			final String ballotId) {

		validateUUID(electionEventId);
		validateUUID(ballotId);

		final Map<String, Object> params = new HashMap<>();
		params.put("ballot.id", ballotId);
		final String result = ballotTextRepository.list(params);
		final JsonObject jsonObject = JsonUtils.getJsonObject(result);
		if (!jsonObject.isEmpty()) {
			return new ResponseEntity<>(result, HttpStatus.OK);
		}
		return new ResponseEntity<>(HttpStatus.NOT_FOUND);
	}

}
