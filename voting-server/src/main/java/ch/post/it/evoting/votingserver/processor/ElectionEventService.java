/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;

@Service
public class ElectionEventService {

	private final ElectionEventRepository electionEventRepository;

	public ElectionEventService(final ElectionEventRepository electionEventRepository) {
		this.electionEventRepository = electionEventRepository;
	}

	/**
	 * Saves the given election event.
	 *
	 * @param electionEventId the election event identifier. Must be non-null.
	 * @param encryptionGroup the G<sub>q</sub> group. Must be non-null.
	 * @return the election event encryption parameters entity that was saved.
	 * @throws NullPointerException      if any input parameter is null.
	 * @throws FailedValidationException if the {@code electionEventId} is invalid.
	 */
	public ElectionEventEntity save(final String electionEventId, final GqGroup encryptionGroup) {
		validateUUID(electionEventId);
		checkNotNull(encryptionGroup);

		final ElectionEventEntity electionEventEntity = new ElectionEventEntity(electionEventId, encryptionGroup);
		return electionEventRepository.save(electionEventEntity);
	}

	/**
	 * Retrieves the election event entity for a given election event id.
	 *
	 * @param electionEventId the election event id.
	 * @return the election event entity.
	 * @throws NullPointerException      if the {@code electionEventId} is null.
	 * @throws FailedValidationException if the {@code electionEventId} is invalid.
	 * @throws IllegalStateException     if no election event is found for the given election event id.
	 */
	@Transactional
	public ElectionEventEntity retrieveElectionEventEntity(final String electionEventId) {
		validateUUID(electionEventId);

		return electionEventRepository.findById(electionEventId)
				.orElseThrow(() -> new IllegalStateException(String.format("Election event not found. [electionEventId: %s]", electionEventId)));
	}

}
