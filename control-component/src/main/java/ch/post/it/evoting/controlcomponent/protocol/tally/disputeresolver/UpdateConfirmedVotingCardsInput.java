/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.tally.disputeresolver;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.hasNoDuplicates;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.domain.tally.disputeresolver.ResolvedConfirmedVote;

public record UpdateConfirmedVotingCardsInput(ImmutableList<ResolvedConfirmedVote> resolvedConfirmedVotes) {

	public UpdateConfirmedVotingCardsInput {
		checkNotNull(resolvedConfirmedVotes);
		checkArgument(!resolvedConfirmedVotes.isEmpty(), "The list of resolved confirmed votes must not be empty.");
		final ImmutableList<String> verificationCardIds = resolvedConfirmedVotes.stream().map(ResolvedConfirmedVote::verificationCardId)
				.collect(ImmutableList.toImmutableList());
		checkArgument(hasNoDuplicates(verificationCardIds),
				"The list of resolved confirmed votes must not contain duplicate verification card ids.");
	}
}
