/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationCardService {

	private static final Logger LOGGER = LoggerFactory.getLogger(VerificationCardService.class);

	private final VerificationCardRepository verificationCardRepository;
	private final VerificationCardStateService verificationCardStateService;

	public VerificationCardService(
			final VerificationCardRepository verificationCardRepository,
			final VerificationCardStateService verificationCardStateService) {
		this.verificationCardRepository = verificationCardRepository;
		this.verificationCardStateService = verificationCardStateService;
	}

	@Transactional
	public void saveVerificationCards(final List<VerificationCardEntity> verificationCardEntities) {
		checkNotNull(verificationCardEntities);

		// Save cards.
		verificationCardRepository.saveAll(verificationCardEntities);

		// Save associated states.
		final List<VerificationCardStateEntity> verificationCardStateEntities = verificationCardEntities.stream()
				.map(VerificationCardEntity::getVerificationCardStateEntity)
				.toList();
		verificationCardStateService.saveVerificationCardStates(verificationCardStateEntities);

		LOGGER.info("Saved verification cards and states. [amount: {}]", verificationCardEntities.size());
	}

	@Transactional
	public VerificationCardEntity getVerificationCardEntity(final String verificationCardId) {
		validateUUID(verificationCardId);

		return verificationCardRepository.findById(verificationCardId)
				.orElseThrow(
						() -> new IllegalStateException(String.format("Verification card not found. [verificationCardId: %s]", verificationCardId)));
	}

	@Transactional
	public VerificationCardEntity getVerificationCardEntityByCredentialId(final String credentialId) {
		validateUUID(credentialId);

		return verificationCardRepository.findByCredentialId(credentialId)
				.orElseThrow(
						() -> new IllegalStateException(String.format("Verification card not found. [credentialId: %s]", credentialId)));
	}

	@Transactional
	public int getAuthenticationAttempts(final String credentialId) {
		validateUUID(credentialId);

		final String verificationCardId = getVerificationCardIdByCredentialId(credentialId);
		return verificationCardStateService.getVerificationCardStateEntity(verificationCardId).getAuthenticationAttempts();
	}

	@Transactional
	public void incrementAuthenticationAttempts(final String credentialId) {
		validateUUID(credentialId);

		final String verificationCardId = getVerificationCardIdByCredentialId(credentialId);
		verificationCardStateService.incrementAuthenticationAttempts(verificationCardId);
	}

	@Transactional
	public long getLastTimestamp(final String credentialId) {
		validateUUID(credentialId);

		final String verificationCardId = getVerificationCardIdByCredentialId(credentialId);
		return verificationCardStateService.getVerificationCardStateEntity(verificationCardId).getLastTimestamp();
	}

	@Transactional
	public String getLastSuccessfulAuthenticationChallenge(final String credentialId) {
		validateUUID(credentialId);

		final String verificationCardId = getVerificationCardIdByCredentialId(credentialId);
		return verificationCardStateService.getVerificationCardStateEntity(verificationCardId).getLastSuccessfulAuthenticationAttempt();
	}

	@Transactional
	public void setLastTimestampAndSuccessfulAuthenticationChallenge(final String credentialId, final long timestamp,
			final String authenticationChallenge) {
		validateUUID(credentialId);
		checkNotNull(authenticationChallenge);

		final String verificationCard = getVerificationCardIdByCredentialId(credentialId);
		verificationCardStateService.setLastTimestampAndSuccessfulAuthenticationChallenge(verificationCard, timestamp, authenticationChallenge);
	}

	private String getVerificationCardIdByCredentialId(final String credentialId) {
		validateUUID(credentialId);

		return verificationCardRepository.findByCredentialId(credentialId)
				.orElseThrow(() -> new IllegalStateException(String.format("Verification card not found. [credentialId: %s]", credentialId)))
				.getVerificationCardId();
	}

}
