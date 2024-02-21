/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.directtrusttool.backend.web.dto;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.Set;

import ch.post.it.evoting.directtrusttool.backend.process.Phase;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

public record SessionProperties(Phase phase, Set<Alias> availableComponents) {

	public SessionProperties {
		checkNotNull(phase);
		checkNotNull(availableComponents);
		checkState(!availableComponents.isEmpty());
	}
}
