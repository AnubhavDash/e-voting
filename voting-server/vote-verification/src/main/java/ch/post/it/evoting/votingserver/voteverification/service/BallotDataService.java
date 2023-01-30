/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.service;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.UncheckedIOException;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.domain.configuration.BallotDataPayload;
import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.ui.ws.rs.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.voteverification.domain.model.ballot.BallotDataEntity;
import ch.post.it.evoting.votingserver.voteverification.domain.model.ballot.BallotDataRepository;

/**
 * Saves and retrieves the ballot data.
 */
@Stateless
public class BallotDataService {

	private static final Logger LOGGER = LoggerFactory.getLogger(BallotDataService.class);

	private final ObjectMapper objectMapper;
	private final BallotDataRepository ballotDataRepository;

	@Inject
	public BallotDataService(final ObjectMapper objectMapper,
			final BallotDataRepository ballotDataRepository) {
		this.objectMapper = objectMapper;
		this.ballotDataRepository = ballotDataRepository;
	}

	/**
	 * Saves the ballot data.
	 *
	 * @param ballotDataPayload the ballot data payload. Must be non-null.
	 * @throws DuplicateEntryException if the ballot data is already saved in the database.
	 * @throws UncheckedIOException    if an error occurs while serializing the ballot.
	 */
	public void saveBallotData(final BallotDataPayload ballotDataPayload) throws DuplicateEntryException, UncheckedIOException {
		checkNotNull(ballotDataPayload);

		final String serializedBallot;
		try {
			serializedBallot = objectMapper.writeValueAsString(ballotDataPayload.ballot());
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException("Failed to serialize ballot.", e);
		}

		final BallotDataEntity ballotDataEntity = new BallotDataEntity.Builder()
				.setBallotId(ballotDataPayload.ballotId())
				.setElectionEventId(ballotDataPayload.electionEventId())
				.setBallotJson(serializedBallot)
				.setBallotTextsJson(ballotDataPayload.ballotTextsJson())
				.build();

		ballotDataRepository.save(ballotDataEntity);
		LOGGER.info("Ballot and ballotTexts successfully saved. [electionEventId: {}, ballotId: {}]",
				ballotDataEntity.getElectionEventId(), ballotDataEntity.getBallotId());
	}

	public Ballot findBallotByElectionEventIdAndBallotId(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		final BallotDataEntity ballotDataEntity = findBallotDataEntity(electionEventId, ballotId);

		try {
			return objectMapper.readValue(ballotDataEntity.getBallotJson(), Ballot.class);
		} catch (final IOException e) {
			throw new UncheckedIOException(
					String.format("Cannot deserialize the ballot from ballot data. [electionEventId: %s, ballotId: %s]",
							ballotDataEntity.getElectionEventId(), ballotDataEntity.getBallotId()), e);
		}
	}

	public String findBallotTextByElectionEventIdAndBallotId(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		final BallotDataEntity ballotDataEntity = findBallotDataEntity(electionEventId, ballotId);

		return ballotDataEntity.getBallotTextsJson();
	}

	private BallotDataEntity findBallotDataEntity(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		validateUUID(electionEventId);
		validateUUID(ballotId);
		return ballotDataRepository.findByElectionEventIdAndBallotId(electionEventId, ballotId);
	}
}
