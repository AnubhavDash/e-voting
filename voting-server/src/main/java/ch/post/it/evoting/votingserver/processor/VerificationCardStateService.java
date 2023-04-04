/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationCardStateService {

	private final VerificationCardStateRepository verificationCardStateRepository;

	public VerificationCardStateService(final VerificationCardStateRepository verificationCardStateRepository) {
		this.verificationCardStateRepository = verificationCardStateRepository;
	}

	@Transactional
	public void saveVerificationCardStates(final List<VerificationCardStateEntity> verificationCardStateEntities) {
		checkNotNull(verificationCardStateEntities);

		verificationCardStateRepository.saveAll(verificationCardStateEntities);
	}

	public VerificationCardStateEntity getVerificationCardStateEntity(final String verificationCardId) {
		return verificationCardStateRepository.findById(verificationCardId)
				.orElseThrow(() -> new IllegalStateException(
						String.format("Verification card state not found. [verificationCardId: %s]", verificationCardId)));
	}

	@Transactional
	public void incrementAuthenticationAttempts(final String verificationCardId) {
		validateUUID(verificationCardId);

		final VerificationCardStateEntity verificationCardStateEntity = getVerificationCardStateEntity(verificationCardId);

		int authenticationAttempts = verificationCardStateEntity.getAuthenticationAttempts();
		verificationCardStateEntity.setAuthenticationAttempts(++authenticationAttempts);

		verificationCardStateRepository.save(verificationCardStateEntity);
	}

	@Transactional
	public void setLastTimestampAndSuccessfulAuthenticationChallenge(final String verificationCardId, final long timestamp,
			final String authenticationChallenge) {
		validateUUID(verificationCardId);
		checkNotNull(authenticationChallenge);

		final VerificationCardStateEntity verificationCardStateEntity = getVerificationCardStateEntity(verificationCardId);
		verificationCardStateEntity.setLastTimestamp(timestamp);
		verificationCardStateEntity.setLastSuccessfulAuthenticationAttempt(authenticationChallenge);

		verificationCardStateRepository.save(verificationCardStateEntity);
	}

}
