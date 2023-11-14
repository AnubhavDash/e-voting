/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.domain.voting.confirmvote.ControlComponentlVCCSharePayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ContextIds;
import ch.post.it.evoting.votingserver.orchestrator.voting.confirmvote.LongVoteCastReturnCodesSharesService;

@Service
public class OrchestratorFacade {

	private final LongVoteCastReturnCodesSharesService longVoteCastReturnCodesSharesService;

	public OrchestratorFacade(
			final LongVoteCastReturnCodesSharesService longVoteCastReturnCodesSharesService) {
		this.longVoteCastReturnCodesSharesService = longVoteCastReturnCodesSharesService;
	}

	public List<ControlComponentlVCCSharePayload> getLongVoteCastReturnCodesContributions(final ContextIds contextIds,
			final GqElement confirmationKey) {
		checkNotNull(contextIds);
		checkNotNull(confirmationKey);

		return longVoteCastReturnCodesSharesService.getLongVoteCastReturnCodesContributions(contextIds, confirmationKey);
	}
}
