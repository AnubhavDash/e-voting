/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.controller;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import ch.post.it.evoting.domain.tally.BallotBoxStatus;
import ch.post.it.evoting.securedatamanager.shared.service.BallotBoxService;

/**
 * The ballot box end-point.
 */
@RestController
@RequestMapping("/sdm-backend/ballotboxes")
public class BallotBoxController {

	private final BallotBoxService ballotBoxService;

	public BallotBoxController(final BallotBoxService ballotBoxService) {
		this.ballotBoxService = ballotBoxService;
	}

	/**
	 * Returns an ballot box identified by election event and its id.
	 *
	 * @param electionEventId the election event id.
	 * @param ballotBoxId     the ballot box id.
	 * @return An ballot box identified by election event and its id.
	 */
	@GetMapping(value = "/electionevent/{electionEventId}/ballotbox/{ballotBoxId}", produces = "application/json")
	@ResponseBody
	public ResponseEntity<String> getBallotBox(
			@PathVariable
			final String electionEventId,
			@PathVariable
			final String ballotBoxId) {

		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		final JsonNode ballotBox = ballotBoxService.getBallotBox(ballotBoxId);

		if (!ballotBox.isEmpty()) {
			return new ResponseEntity<>(ballotBox.toString(), HttpStatus.OK);
		}

		return new ResponseEntity<>(HttpStatus.NOT_FOUND);
	}

	/**
	 * Returns a list of all ballot boxes.
	 *
	 * @param electionEventId the election event id.
	 * @return The list of ballot boxes.
	 */
	@GetMapping(value = "/electionevent/{electionEventId}", produces = "application/json")
	@ResponseBody
	public String getBallotBoxes(
			@PathVariable
			final String electionEventId) {

		validateUUID(electionEventId);

		return ballotBoxService.getBallotBoxes(electionEventId);
	}

	/**
	 * Change the state of the ballot box from ready to signed for a given election event and ballot box id.
	 *
	 * @param electionEventId the election event id.
	 * @param ballotBoxId     the ballot box id.
	 * @return HTTP status code 200 - If the ballot box is successfully signed. HTTP status code 404 - If the resource is not found. HTTP status code
	 * 412 - If the ballot box is already signed.
	 */
	@PutMapping(value = "/electionevent/{electionEventId}/ballotbox/{ballotBoxId}")
	public ResponseEntity<Void> signBallotBox(
			@PathVariable
			final String electionEventId,
			@PathVariable
			final String ballotBoxId) {

		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		ballotBoxService.sign(ballotBoxId);

		return new ResponseEntity<>(HttpStatus.OK);
	}

	@GetMapping(value = "/electionevent/{electionEventId}/ballotbox/{ballotBoxId}/status", produces = "application/json")
	@ResponseBody
	public ResponseEntity<BallotBoxStatus> getBallotBoxStatus(
			@PathVariable
			final String electionEventId,
			@PathVariable
			final String ballotBoxId) {

		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		final BallotBoxStatus ballotBoxStatus = ballotBoxService.getBallotBoxStatus(ballotBoxId);

		return new ResponseEntity<>(ballotBoxStatus, HttpStatus.OK);
	}

}
