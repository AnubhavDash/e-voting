/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.tally;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetInitialPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetShufflePayload;

public record MixDecryptOnlineResponsePayload(MixnetInitialPayload mixnetInitialPayload,
											  MixnetShufflePayload mixnetShufflePayload) {

	public MixDecryptOnlineResponsePayload {

		checkNotNull(mixnetShufflePayload);
		if (mixnetInitialPayload != null) {
			checkArgument(mixnetInitialPayload.getElectionEventId().equals(mixnetShufflePayload.getElectionEventId()));
			checkArgument(mixnetInitialPayload.getBallotBoxId().equals(mixnetShufflePayload.getBallotBoxId()));
		}
	}

}
