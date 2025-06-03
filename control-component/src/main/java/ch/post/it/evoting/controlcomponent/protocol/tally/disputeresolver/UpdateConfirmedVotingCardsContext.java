/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.tally.disputeresolver;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.collection.ImmutableMap;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;
import ch.post.it.evoting.evotinglibraries.domain.validations.Validations;

public record UpdateConfirmedVotingCardsContext(int ccrIndex, String electionEventId,
												ImmutableMap<String, ImmutableList<String>> longVoteCastReturnCodesAllowLists) {

	public UpdateConfirmedVotingCardsContext {
		checkArgument(ControlComponentNode.ids().contains(ccrIndex), "The CCR's index must be a valid Control Component Node ID.");
		validateUUID(electionEventId);

		checkNotNull(longVoteCastReturnCodesAllowLists);
		checkArgument(!longVoteCastReturnCodesAllowLists.isEmpty(), "The long Vote Cast Return Codes allow list must have at least one element.");
		checkArgument(longVoteCastReturnCodesAllowLists.values().stream()
						.allMatch(lVCCAllowList -> lVCCAllowList.stream().allMatch(lVCC -> lVCC.length() == BASE64_ENCODED_HASH_OUTPUT_LENGTH)),
				"The length of the long Vote Cast Return Codes allow list elements must be equal to l_HB64. [l_HB64: %s]",
				BASE64_ENCODED_HASH_OUTPUT_LENGTH);
		longVoteCastReturnCodesAllowLists.forEach((key, value) -> {
			validateUUID(key);
			value.forEach(Validations::validateBase64Encoded);
		});
	}
}
