/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.cryptoprimitives.domain.election.CombinedCorrectnessInformation;

@Service
public class VerificationCardSetService {

	private static final Logger LOGGER = LoggerFactory.getLogger(VerificationCardSetService.class);

	private final ElectionEventService electionEventService;
	private final VerificationCardSetRepository verificationCardSetRepository;

	public VerificationCardSetService(
			final ElectionEventService electionEventService,
			final VerificationCardSetRepository verificationCardSetRepository) {
		this.electionEventService = electionEventService;
		this.verificationCardSetRepository = verificationCardSetRepository;
	}

	@Transactional
	public VerificationCardSetEntity save(final VerificationCardSetEntity verificationCardSetEntity) {
		checkNotNull(verificationCardSetEntity);

		return verificationCardSetRepository.save(verificationCardSetEntity);
	}

	@Transactional
	public boolean exists(final String verificationCardSetId) {
		validateUUID(verificationCardSetId);

		return verificationCardSetRepository.existsByVerificationCardSetId(verificationCardSetId);
	}

	@Transactional
	public int numberOfVotingCardSets(final String electionEventId) {
		validateUUID(electionEventId);

		return verificationCardSetRepository.countAllByElectionEventEntity_ElectionEventId(electionEventId);
	}

	@Transactional
	public VerificationCardSetEntity getVerificationCardSet(final String verificationCardSetId) {
		validateUUID(verificationCardSetId);

		return verificationCardSetRepository.findByVerificationCardSetId(verificationCardSetId)
				.orElseThrow(() -> new IllegalStateException(
						String.format("Verification card set not found. [verificationCardSetId: %s]", verificationCardSetId)));
	}

	@Transactional
	public VerificationCardSetEntity updateAllowList(final String electionEventId, final String verificationCardSetId,
			final List<String> payloadAllowList, final CombinedCorrectnessInformation combinedCorrectnessInformation) {

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);
		checkNotNull(payloadAllowList);

		if (exists(verificationCardSetId)) {
			final VerificationCardSetEntity verificationCardSetEntity = getVerificationCardSet(verificationCardSetId);

			// Update allow list.
			final List<String> existingAllowList = verificationCardSetEntity.getPartialChoiceReturnCodesAllowList();
			final List<String> mergedAllowList = new ArrayList<>(existingAllowList);
			mergedAllowList.addAll(payloadAllowList);
			verificationCardSetEntity.setPartialChoiceReturnCodesAllowList(mergedAllowList);

			final VerificationCardSetEntity savedVerificationCardSetEntity = save(verificationCardSetEntity);
			LOGGER.debug("Allow list updated. [electionEventId: {}, verificationCardSetId: {}]", electionEventId, verificationCardSetId);

			return savedVerificationCardSetEntity;
		} else {
			// Create a new verification card set.
			final ElectionEventEntity electionEventEntity = electionEventService.getElectionEventEntity(electionEventId);
			final VerificationCardSetEntity newVerificationCardSetEntity = new VerificationCardSetEntity(verificationCardSetId,
					electionEventEntity);

			// Set combined correctness information.
			newVerificationCardSetEntity.setCombinedCorrectnessInformation(combinedCorrectnessInformation);

			// Set allow list.
			newVerificationCardSetEntity.setPartialChoiceReturnCodesAllowList(payloadAllowList);

			final VerificationCardSetEntity savedVerificationCardSetEntity = save(newVerificationCardSetEntity);
			LOGGER.debug("New verification card set saved. [electionEventId: {}, verificationCardSetId: {}]", electionEventId, verificationCardSetId);

			return savedVerificationCardSetEntity;
		}
	}

	/**
	 * Sets the given long vote cast return codes allow list into the verification card set corresponding to the given verification card set id.
	 *
	 * @param verificationCardSetId            the verification card set id. Must be non-null and a valid UUID.
	 * @param longVoteCastReturnCodesAllowList the long vote cast return codes allow list. Must be non-null.
	 */
	@Transactional
	public void setLongVoteCastReturnCodesAllowList(final String verificationCardSetId, final List<String> longVoteCastReturnCodesAllowList) {
		LOGGER.info("Updating verification card set with long vote cast return codes allow list... [verificationCardSetId: {}]",
				verificationCardSetId);

		validateUUID(verificationCardSetId);
		final List<String> longVoteCastReturnCodesAllowListImmutableCopy = List.copyOf(checkNotNull(longVoteCastReturnCodesAllowList));

		final VerificationCardSetEntity verificationCardSetEntity =
				verificationCardSetRepository.findByVerificationCardSetId(verificationCardSetId)
						.orElseThrow(() -> new IllegalStateException(
								String.format("Could not find any matching verification card set [verificationCardSetId: %s]",
										verificationCardSetId)));

		verificationCardSetEntity.setLongVoteCastReturnCodesAllowList(longVoteCastReturnCodesAllowListImmutableCopy);

		LOGGER.info("Successfully updated verification card set with long vote cast return codes allow list. [verificationCardSetId: {}]",
				verificationCardSetId);
	}
}
