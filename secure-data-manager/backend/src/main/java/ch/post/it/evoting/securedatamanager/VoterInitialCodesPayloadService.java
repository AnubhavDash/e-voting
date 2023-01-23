/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.validations.FailedValidationException;
import ch.post.it.evoting.domain.configuration.setupvoting.VoterInitialCodesPayload;

/**
 * Allows saving, retrieving and finding voter initial codes payloads.
 */
@Service
public class VoterInitialCodesPayloadService {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterInitialCodesPayloadService.class);

	private final VoterInitialCodesPayloadFileRepository voterInitialCodesPayloadFileRepository;

	public VoterInitialCodesPayloadService(final VoterInitialCodesPayloadFileRepository voterInitialCodesPayloadFileRepository) {
		this.voterInitialCodesPayloadFileRepository = voterInitialCodesPayloadFileRepository;
	}

	/**
	 * Saves a voter initial codes payload in the corresponding election event folder.
	 *
	 * @param voterInitialCodesPayload the voter initial codes payload to save. Must be non-null.
	 * @param votingCardSetId          the voting card set id. Must be non-null and a valid UUID.
	 * @throws NullPointerException      if any parameter is null.
	 * @throws FailedValidationException if the voting card set id is not a valid UUID.
	 */
	public void save(final VoterInitialCodesPayload voterInitialCodesPayload, final String votingCardSetId) {
		checkNotNull(voterInitialCodesPayload);
		validateUUID(votingCardSetId);

		final String electionEventId = voterInitialCodesPayload.electionEventId();

		voterInitialCodesPayloadFileRepository.save(voterInitialCodesPayload, votingCardSetId);

		LOGGER.info("Saved voter initial codes payload. [electionEventId: {}, votingCardSetId: {}]", electionEventId, votingCardSetId);
	}

	/**
	 * Loads the voter initial codes payload for the given {@code electionEventId} and {@code votingCardSetId}.
	 *
	 * @param electionEventId the election event id. Must be non-null and a valid UUID.
	 * @param votingCardSetId the voting card set id. Must be non-null and a valid UUID.
	 * @return the voter initial codes payload for this {@code electionEventId} and {@code votingCardSetId}.
	 * @throws NullPointerException      if any parameter is null.
	 * @throws FailedValidationException if any parameter is not a valid UUID.
	 */
	public VoterInitialCodesPayload load(final String electionEventId, final String votingCardSetId) {
		validateUUID(electionEventId);
		validateUUID(votingCardSetId);

		final VoterInitialCodesPayload voterInitialCodesPayload = voterInitialCodesPayloadFileRepository.findByElectionEventIdAndVotingCardSetId(
						electionEventId, votingCardSetId)
				.orElseThrow(() -> new IllegalStateException(
						String.format("Requested voter initial codes payload is not present. [electionEventId: %s, votingCardSetId: %s]",
								electionEventId, votingCardSetId)));

		LOGGER.info("Loaded voter initial codes payload. [electionEventId: {}, votingCardSetId: {}]", electionEventId, votingCardSetId);

		return voterInitialCodesPayload;
	}

}
