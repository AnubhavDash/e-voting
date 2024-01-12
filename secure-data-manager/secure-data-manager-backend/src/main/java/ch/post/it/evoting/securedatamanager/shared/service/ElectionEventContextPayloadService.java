/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.service;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.UncheckedIOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;
import ch.post.it.evoting.securedatamanager.shared.JsonConstants;
import ch.post.it.evoting.securedatamanager.shared.repository.ElectionEventContextPayloadFileRepository;
import ch.post.it.evoting.securedatamanager.shared.repository.ElectionEventContextRepository;

/**
 * Allows saving, retrieving and finding existing election event context payloads.
 */
@Service
public class ElectionEventContextPayloadService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ElectionEventContextPayloadService.class);

	private final ObjectMapper objectMapper;
	private final ElectionEventContextRepository electionEventContextRepository;
	private final ElectionEventContextPayloadFileRepository electionEventContextPayloadFileRepository;

	public ElectionEventContextPayloadService(
			final ObjectMapper objectMapper,
			final ElectionEventContextRepository electionEventContextRepository,
			final ElectionEventContextPayloadFileRepository electionEventContextPayloadFileRepository) {
		this.objectMapper = objectMapper;
		this.electionEventContextRepository = electionEventContextRepository;
		this.electionEventContextPayloadFileRepository = electionEventContextPayloadFileRepository;
	}

	/**
	 * Saves an election event context payload in the corresponding election event folder.
	 *
	 * @param electionEventContextPayload the election event context payload to save.
	 * @throws NullPointerException if {@code electionEventContext} is null.
	 */
	public void save(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);

		final String electionEventId = electionEventContextPayload.getElectionEventContext().electionEventId();

		electionEventContextPayloadFileRepository.save(electionEventContextPayload);
		LOGGER.info("Saved election event context payload. [electionEventId: {}]", electionEventId);

		final ObjectNode electionEventContextNode = objectMapper.createObjectNode();
		electionEventContextNode.put(JsonConstants.ID, electionEventId);
		electionEventContextNode.put(JsonConstants.UPLOADED, "false");
		electionEventContextNode.put(JsonConstants.STATUS, "READY");
		try {
			electionEventContextRepository.save(objectMapper.writeValueAsString(electionEventContextNode));
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException(e);
		}
		LOGGER.info("Saved election event context entity. [electionEventId: {}]", electionEventId);
	}

	/**
	 * Checks if the election event context payload is present for the given election event id.
	 *
	 * @param electionEventId the election event id to check.
	 * @return {@code true} if the election event context payload is present, {@code false} otherwise.
	 * @throws FailedValidationException if {@code electionEventId} is invalid.
	 */
	public boolean exist(final String electionEventId) {
		validateUUID(electionEventId);

		return electionEventContextPayloadFileRepository.existsById(electionEventId);
	}

	/**
	 * Loads the election event context payload for the given {@code electionEventId}. The result of this method is cached.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @return the election event context payload for this {@code electionEventId}.
	 * @throws FailedValidationException if {@code electionEventId} is invalid.
	 * @throws IllegalStateException     if the requested election event context is not present.
	 */
	@Cacheable("electionEventContextPayloads")
	public ElectionEventContextPayload load(final String electionEventId) {
		validateUUID(electionEventId);

		final ElectionEventContextPayload payload = electionEventContextPayloadFileRepository.findById(electionEventId)
				.orElseThrow(() -> new IllegalStateException(
						String.format("Requested election event context payload is not present. [electionEventId: %s]", electionEventId)));

		LOGGER.info("Loaded election event context payload. [electionEventId: {}]", electionEventId);

		return payload;
	}

	/**
	 * Loads the encryption group for the given {@code electionEventId}. The result of this method is cached.
	 *
	 * @param electionEventId the election event id for which to get the encryption group. Must be non-null and a valid UUID.
	 * @return the encryption group.
	 * @throws FailedValidationException if {@code electionEventId} is not a valid UUID.
	 * @throws IllegalStateException     if the election event context payload is not found for this {@code electionEventId}.
	 */
	@Cacheable("gqGroups")
	public GqGroup loadEncryptionGroup(final String electionEventId) {
		validateUUID(electionEventId);

		return load(electionEventId).getEncryptionGroup();
	}

	/**
	 * Loads the small primes for the given {@code electionEventId}.
	 *
	 * @param electionEventId the election event id for which to get the small primes. Must be non-null and a valid UUID.
	 * @return the small primes.
	 * @throws FailedValidationException if {@code electionEventId} is not a valid UUID.
	 * @throws IllegalStateException     if the election event context payload is not found for this {@code electionEventId}.
	 */
	public GroupVector<PrimeGqElement, GqGroup> loadSmallPrimes(final String electionEventId) {
		validateUUID(electionEventId);

		return load(electionEventId).getSmallPrimes();
	}

}
