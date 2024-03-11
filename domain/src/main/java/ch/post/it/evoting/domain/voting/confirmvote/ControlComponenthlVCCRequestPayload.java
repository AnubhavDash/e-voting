/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.voting.confirmvote;

import static ch.post.it.evoting.evotinglibraries.domain.validations.ControlComponentPayloadListValidation.validate;

import java.util.Comparator;
import java.util.List;

public record ControlComponenthlVCCRequestPayload(List<ControlComponenthlVCCPayload> controlComponenthlVCCPayloads) {
	public ControlComponenthlVCCRequestPayload(final List<ControlComponenthlVCCPayload> controlComponenthlVCCPayloads) {
		this.controlComponenthlVCCPayloads = validate(controlComponenthlVCCPayloads);

	}

	public List<ControlComponenthlVCCPayload> controlComponenthlVCCPayloads() {
		return controlComponenthlVCCPayloads.stream()
				.sorted(Comparator.comparingInt(ControlComponenthlVCCPayload::getNodeId))
				.toList();
	}
}
