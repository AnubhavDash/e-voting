/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */

package ch.post.it.evoting.votingserver.messagebrokerorchestrator.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.ControlComponentBallotBoxPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.ControlComponentShufflePayload;
import ch.post.it.evoting.domain.tally.ConfirmedEncryptedVotesPayload;
import ch.post.it.evoting.domain.tally.MixDecryptOnlinePayload;

@Service
public class MixnetPayloadService {

	private final ObjectMapper objectMapper;
	private final InitialPayloadRepository initialPayloadRepository;
	private final ShufflePayloadRepository shufflePayloadRepository;
	private final ConfirmedEncryptedVotesPayloadRepository confirmedEncryptedVotesPayloadRepository;

	public MixnetPayloadService(
			final ObjectMapper objectMapper,
			final InitialPayloadRepository initialPayloadRepository,
			final ShufflePayloadRepository shufflePayloadRepository,
			final ConfirmedEncryptedVotesPayloadRepository confirmedEncryptedVotesPayloadRepository) {
		this.objectMapper = objectMapper;
		this.initialPayloadRepository = initialPayloadRepository;
		this.shufflePayloadRepository = shufflePayloadRepository;
		this.confirmedEncryptedVotesPayloadRepository = confirmedEncryptedVotesPayloadRepository;
	}

	@Transactional
	public void saveConfirmedEncryptedVotesPayload(final ConfirmedEncryptedVotesPayload confirmedEncryptedVotesPayload) {
		checkNotNull(confirmedEncryptedVotesPayload);

		final String electionEventId = confirmedEncryptedVotesPayload.getElectionEventId();
		final String ballotBoxId = confirmedEncryptedVotesPayload.getBallotBoxId();
		final int nodeId = confirmedEncryptedVotesPayload.getNodeId();

		final byte[] payload;
		try {
			payload = objectMapper.writeValueAsBytes(confirmedEncryptedVotesPayload);
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException("Failed to serialize confirmed encrypted votes payload.", e);
		}

		final ConfirmedEncryptedVotesPayloadEntity confirmedEncryptedVotesPayloadEntity = new ConfirmedEncryptedVotesPayloadEntity(electionEventId,
				ballotBoxId, nodeId, payload);

		confirmedEncryptedVotesPayloadRepository.save(confirmedEncryptedVotesPayloadEntity);
	}

	@Transactional
	public void saveShufflePayload(final ControlComponentShufflePayload mixnetShufflePayload) {
		checkNotNull(mixnetShufflePayload);

		final String electionEventId = mixnetShufflePayload.getElectionEventId();
		final String ballotBoxId = mixnetShufflePayload.getBallotBoxId();
		final int nodeId = mixnetShufflePayload.getNodeId();

		try {
			final byte[] payload = objectMapper.writeValueAsBytes(mixnetShufflePayload);

			final InitialPayloadEntity initialPayloadEntity =
					initialPayloadRepository.findByElectionEventIdAndBallotBoxId(electionEventId, ballotBoxId)
							.orElseThrow(
									() -> new IllegalStateException(
											"ControlComponentBallotBoxPayload hasn't been saved before saving ControlComponentShufflePayload."));
			final ShufflePayloadEntity shufflePayloadEntity =
					new ShufflePayloadEntity(electionEventId, ballotBoxId, nodeId, payload, initialPayloadEntity);

			shufflePayloadRepository.save(shufflePayloadEntity);
		} catch (final JsonProcessingException ex) {
			throw new UncheckedIOException("Failed to process the mixing DTO", ex);
		}
	}

	@Transactional
	public void saveControlComponentBallotBoxPayload(final ControlComponentBallotBoxPayload controlComponentBallotBoxPayload) {
		checkNotNull(controlComponentBallotBoxPayload);

		final String electionEventId = controlComponentBallotBoxPayload.getElectionEventId();
		final String ballotBoxId = controlComponentBallotBoxPayload.getBallotBoxId();

		try {
			final byte[] initialPayload = objectMapper.writeValueAsBytes(controlComponentBallotBoxPayload);

			final InitialPayloadEntity initialPayloadEntity = new InitialPayloadEntity(electionEventId, ballotBoxId, initialPayload);

			initialPayloadRepository.save(initialPayloadEntity);
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException("Could not serialize control component ballot box payload", e);
		}
	}

	@Transactional
	public int countMixDecryptOnlinePayloads(final String electionEventId, final String ballotBoxId) {
		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		return shufflePayloadRepository.countByElectionEventIdAndBallotBoxId(electionEventId, ballotBoxId);
	}

	@Transactional
	public Optional<MixDecryptOnlinePayload> getMixnetPayloads(final String electionEventId, final String ballotBoxId) {
		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		final List<ConfirmedEncryptedVotesPayloadEntity> confirmedEncryptedVotesPayloadEntities =
				confirmedEncryptedVotesPayloadRepository.findByElectionEventIdAndBallotBoxId(electionEventId, ballotBoxId).stream()
						.sorted(Comparator.comparingInt(ConfirmedEncryptedVotesPayloadEntity::getNodeId))
						.toList();

		if (confirmedEncryptedVotesPayloadEntities.size() != 4) {
			return Optional.empty();
		}

		final Optional<InitialPayloadEntity> optionalInitialPayloadEntity = initialPayloadRepository.findByElectionEventIdAndBallotBoxId(
				electionEventId, ballotBoxId);

		if (optionalInitialPayloadEntity.isEmpty()) {
			return Optional.empty();
		}

		final InitialPayloadEntity initialPayloadEntity = optionalInitialPayloadEntity.get();

		final List<ShufflePayloadEntity> shufflePayloadEntities =
				shufflePayloadRepository.findByElectionEventIdAndBallotBoxId(electionEventId, ballotBoxId).stream()
						.sorted(Comparator.comparingInt(ShufflePayloadEntity::getNodeId))
						.toList();

		if (shufflePayloadEntities.size() != 4) {
			return Optional.empty();
		}

		return Optional.of(createMixDecryptOnlinePayload(confirmedEncryptedVotesPayloadEntities, initialPayloadEntity, shufflePayloadEntities));
	}

	@Transactional
	public List<ControlComponentShufflePayload> getControlComponentShufflePayloads(final String electionEventId, final String ballotBoxId) {
		validateUUID(electionEventId);
		validateUUID(ballotBoxId);

		return shufflePayloadRepository.findByElectionEventIdAndBallotBoxId(electionEventId, ballotBoxId)
				.stream()
				.map(ShufflePayloadEntity::getShufflePayload)
				.map(bytes -> {
					try {
						return objectMapper.readValue(bytes, ControlComponentShufflePayload.class);
					} catch (final IOException e) {
						throw new UncheckedIOException("Couldn't deserialize a ControlComponentShufflePayload", e);
					}
				})
				.toList();
	}

	private MixDecryptOnlinePayload createMixDecryptOnlinePayload(
			final List<ConfirmedEncryptedVotesPayloadEntity> confirmedEncryptedVotesPayloadEntities,
			final InitialPayloadEntity initialPayloadEntity, final List<ShufflePayloadEntity> shufflePayloadEntities) {

		final List<ConfirmedEncryptedVotesPayload> confirmedEncryptedVotesPayloads = confirmedEncryptedVotesPayloadEntities.stream()
				.map(confirmedEncryptedVotesPayloadEntity -> {
					try {
						return objectMapper.readValue(confirmedEncryptedVotesPayloadEntity.getConfirmedEncryptedVotesPayload(),
								ConfirmedEncryptedVotesPayload.class);
					} catch (final IOException e) {
						throw new UncheckedIOException("Error deserializing confirmed encrypted votes payload.", e);
					}
				})
				.toList();

		final ControlComponentBallotBoxPayload controlComponentBallotBoxPayload;
		try {
			controlComponentBallotBoxPayload = objectMapper.readValue(initialPayloadEntity.getInitialPayload(),
					ControlComponentBallotBoxPayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Error deserialiazing ControlComponentBallotBoxPayload", e);
		}

		final List<ControlComponentShufflePayload> controlComponentShufflePayloads = shufflePayloadEntities.stream()
				.map(shufflePayloadEntity -> {
					try {
						return objectMapper.readValue(shufflePayloadEntity.getShufflePayload(), ControlComponentShufflePayload.class);
					} catch (final IOException e) {
						throw new UncheckedIOException("Error deserialiazing ControlComponentShufflePayload", e);
					}
				})
				.toList();

		final String electionEventId = initialPayloadEntity.getElectionEventId();
		final String ballotBoxId = initialPayloadEntity.getBallotBoxId();

		return new MixDecryptOnlinePayload(electionEventId, ballotBoxId, confirmedEncryptedVotesPayloads, controlComponentBallotBoxPayload,
				controlComponentShufflePayloads);

	}

}