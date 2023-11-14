/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.GqGroupGenerator;
import ch.post.it.evoting.evotinglibraries.domain.common.ContextIds;
import ch.post.it.evoting.votingserver.orchestrator.voting.confirmvote.LongVoteCastReturnCodesSharesService;

@DisplayName("OrchestratorFacade calling")
class OrchestratorFacadeTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final GqGroup GQ_GROUP = GroupTestData.getGroupP59();

	private static OrchestratorFacade orchestratorFacade;

	private ContextIds contextIds;

	@BeforeAll
	static void beforeAll() {
		final LongVoteCastReturnCodesSharesService longVoteCastReturnCodesSharesService = mock(LongVoteCastReturnCodesSharesService.class);
		orchestratorFacade = new OrchestratorFacade(longVoteCastReturnCodesSharesService);
	}

	@BeforeEach
	void setup() {
		final String electionEventId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String verificationCardSetId = RANDOM.genRandomBase16String(ID_LENGTH);
		final String verificationCardId = RANDOM.genRandomBase16String(ID_LENGTH);
		contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
	}

	@DisplayName("getLongVoteCastReturnCodesContributions with null arguments throws a NullPointerException")
	@Test
	void getLongVoteCastReturnCodesContributionsWithNullArgumentsThrows() {
		final GqElement confirmationKey = new GqGroupGenerator(GQ_GROUP).genMember();
		assertThrows(NullPointerException.class, () -> orchestratorFacade.getLongVoteCastReturnCodesContributions(null, confirmationKey));
		assertThrows(NullPointerException.class, () -> orchestratorFacade.getLongVoteCastReturnCodesContributions(contextIds, null));
	}
}
