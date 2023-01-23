/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;
import java.util.Objects;

public record VoterInitialCodesPayload(String electionEventId,
									   String verificationCardSetId,
									   List<VoterInitialCodes> voterInitialCodes) {

	public VoterInitialCodesPayload(
			final String electionEventId,
			final String verificationCardSetId,
			final List<VoterInitialCodes> voterInitialCodes) {

		this.electionEventId = validateUUID(electionEventId);
		this.verificationCardSetId = validateUUID(verificationCardSetId);
		this.voterInitialCodes = List.copyOf(checkNotNull(voterInitialCodes));

		checkArgument(!this.voterInitialCodes.isEmpty(), "The voter initial codes list must not be empty.");
		checkArgument(this.voterInitialCodes.stream().allMatch(Objects::nonNull),
				"The voter initial codes list must not contain null elements.");
	}

	@Override
	public List<VoterInitialCodes> voterInitialCodes() {
		return List.copyOf(voterInitialCodes);
	}

}
