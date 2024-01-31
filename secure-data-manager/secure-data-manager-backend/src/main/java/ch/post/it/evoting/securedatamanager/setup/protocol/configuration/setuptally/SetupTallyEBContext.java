/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setuptally;

import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.math.GqGroup;

/**
 * Regroups the context needed by the SetupTallyEB algorithm.
 *
 * @param encryptionGroup                (p, q, g), the group. Must be non-null.
 * @param electionEventId                ee, the election event id. Must be non-null and a valid UUID.
 * @param maximumNumberOfWriteInsPlusOne &delta;<sub>max</sub>, the maximum number of write-ins plus one. Must be in range (0, &delta;<sub>sup</sub>].
 */
public record SetupTallyEBContext(GqGroup encryptionGroup, String electionEventId, int maximumNumberOfWriteInsPlusOne) {

	public SetupTallyEBContext {
		checkNotNull(encryptionGroup);
		validateUUID(electionEventId);
		checkArgument(maximumNumberOfWriteInsPlusOne > 0, "The maximum number of write-ins plus one must be strictly positive.");

		final int delta_sup = MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS + 1;
		checkArgument(maximumNumberOfWriteInsPlusOne <= delta_sup,
				"The maximum number of write-ins plus one must be smaller or equal to the maximum supported number of write-ins plus one. [delta_max: %s, delta_sup: %s]",
				maximumNumberOfWriteInsPlusOne, delta_sup);
	}
}
