/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.confirmvote;

import static com.google.common.base.Preconditions.checkNotNull;

public record VoteCastReturnCodeResponsePayload(String voteCastCode) {

	public VoteCastReturnCodeResponsePayload {
		checkNotNull(voteCastCode);
	}
}
