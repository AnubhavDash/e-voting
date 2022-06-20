/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.voting.sendvote;

import static ch.post.it.evoting.cryptoprimitives.utils.Validations.allEqual;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

public record CombinedControlComponentPartialDecryptPayload(List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads) {

	public CombinedControlComponentPartialDecryptPayload {
		checkNotNull(controlComponentPartialDecryptPayloads);
		checkConsistency(controlComponentPartialDecryptPayloads);
	}

	private void checkConsistency(final List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads) {
		checkArgument(controlComponentPartialDecryptPayloads.size() == 4, "There must be contributions from 4 nodes.");
		checkArgument(allEqual(controlComponentPartialDecryptPayloads.stream(), ControlComponentPartialDecryptPayload::getEncryptionGroup),
				"The contribution payloads do not have all the same group.");
		checkArgument(
				allEqual(controlComponentPartialDecryptPayloads.stream(), payload -> payload.getPartiallyDecryptedEncryptedPCC().contextIds()),
				"The contribution payloads do not have all the same contextIds.");

		final List<Integer> nodeIds = controlComponentPartialDecryptPayloads.stream()
				.map(payload -> payload.getPartiallyDecryptedEncryptedPCC().nodeId())
				.distinct().toList();
		checkArgument(nodeIds.size() == 4, "There must be 4 different node ids.");
	}

}
