/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.voting.sendvote;

import static ch.post.it.evoting.cryptoprimitives.utils.Validations.allEqual;
import static ch.post.it.evoting.evotinglibraries.domain.validations.ControlComponentPayloadListValidation.validate;
import static com.google.common.base.Preconditions.checkArgument;

import java.util.List;

public record CombinedControlComponentPartialDecryptPayload(List<ControlComponentPartialDecryptPayload> controlComponentPartialDecryptPayloads) {

	public CombinedControlComponentPartialDecryptPayload {
		validate(controlComponentPartialDecryptPayloads);
		checkArgument(
				allEqual(controlComponentPartialDecryptPayloads.stream(), payload -> payload.getPartiallyDecryptedEncryptedPCC().contextIds()),
				"All control component partial decrypt payloads must have the same contextIds.");
	}

}
