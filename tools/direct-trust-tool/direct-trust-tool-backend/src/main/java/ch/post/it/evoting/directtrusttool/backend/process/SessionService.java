/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.directtrusttool.backend.process;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.directtrusttool.backend.model.ComponentStorageRepository;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

@Service
public class SessionService {
	private static final String SESSION_PHASE_KEY = "phase";

	private final ComponentStorageRepository componentStorageRepository;
	private final Set<Alias> availableComponents;

	private static final Logger LOGGER = LoggerFactory.getLogger(SessionService.class);

	public SessionService(final ComponentStorageRepository componentStorageRepository,
			@Value("${app.component.available:#{null}}")
			final List<String> availableComponents) {
		this.componentStorageRepository = componentStorageRepository;
		if (availableComponents == null || availableComponents.isEmpty()) {
			this.availableComponents = Set.of(Alias.values());
		} else {
			this.availableComponents = availableComponents.stream()
					.map(Alias::getByComponentName)
					.collect(Collectors.toSet());
		}
	}

	public String createNewSession() {
		return UUID.randomUUID().toString().replace("-", "");
	}

	public Phase getSessionPhase(final String sessionId) {
		validateUUID(sessionId);

		return Optional.ofNullable(componentStorageRepository.getGlobalStorageKey(sessionId, SESSION_PHASE_KEY))
				.map(Phase::valueOf)
				.orElse(Phase.GENERATE_KEYSTORE);
	}

	public void setPhase(final String sessionId, final Phase phase) {
		componentStorageRepository.putGlobalStorageKey(sessionId, SESSION_PHASE_KEY, phase.name());
	}

	public void deleteSession(final String sessionId) {
		componentStorageRepository.deleteStorage(sessionId);
	}

	public Set<Alias> getAvailableComponents() {
		return availableComponents;
	}

}
