package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import java.util.concurrent.ExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;

import ch.post.it.evoting.securedatamanager.services.domain.model.status.Status;
import ch.post.it.evoting.securedatamanager.services.infrastructure.service.ConfigurationEntityStatusService;
import ch.post.it.evoting.securedatamanager.services.infrastructure.votingcardset.VotingCardSetRepository;

@Component
public class VotingCardSetGenerationStatusEventListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(
			VotingCardSetGenerationStatusEventListener.class);
	private final ConfigurationEntityStatusService configurationEntityStatusService;
	private final VotingCardSetRepository votingCardSetRepository;
	private final Cache<String, GenerationStatus> generationStatusCache;

	public VotingCardSetGenerationStatusEventListener(final ConfigurationEntityStatusService configurationEntityStatusService,
			final VotingCardSetRepository votingCardSetRepository,
			final Cache<String, GenerationStatus> generationStatusCache) {
		this.configurationEntityStatusService = configurationEntityStatusService;
		this.votingCardSetRepository = votingCardSetRepository;
		this.generationStatusCache = generationStatusCache;
	}

	@EventListener()
	public void listen(final VotingCardSetGenerationStatusEvent event) throws ExecutionException, InterruptedException {
		final String verificationCardSetId = event.getVerificationCardSetId();
		final GenerationType processingEventType = event.getType();

		LOGGER.debug("Received spring generation event. [verificationCardSetId: {}, generationStatusType: {}]", verificationCardSetId,
				processingEventType);

		final GenerationStatus status = generationStatusCache.getIfPresent(verificationCardSetId);
		if (status != null) {
			updateStatus(event);
		} else {
			addStatus(event);
		}

		if (status.isAllCompleted()) {
			configurationEntityStatusService.update(Status.GENERATED.name(), verificationCardSetId, votingCardSetRepository);
			LOGGER.info("Voting card set is generated. [verificationCardSetId: {}]", verificationCardSetId);
		}

	}

	private void addStatus(final VotingCardSetGenerationStatusEvent event) {
		final GenerationStatus newStatus = new GenerationStatus();
		newStatus.updateStatus(event);
		generationStatusCache.put(event.getVerificationCardSetId(), newStatus);
	}

	private void updateStatus(final VotingCardSetGenerationStatusEvent event) throws ExecutionException, InterruptedException {
		final GenerationStatus generationStatus = generationStatusCache.getIfPresent(event.getVerificationCardSetId());
		generationStatus.updateStatus(event);
	}

}

