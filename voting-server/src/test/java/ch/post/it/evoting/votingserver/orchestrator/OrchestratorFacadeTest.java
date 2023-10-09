/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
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
import ch.post.it.evoting.domain.voting.sendvote.CombinedControlComponentPartialDecryptPayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ContextIds;
import ch.post.it.evoting.evotinglibraries.domain.common.EncryptedVerifiableVote;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.election.SetupComponentPublicKeys;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.ElectionEventContextService;
import ch.post.it.evoting.votingserver.orchestrator.configuration.setupvoting.SetupComponentPublicKeysService;
import ch.post.it.evoting.votingserver.orchestrator.voting.confirmvote.LongVoteCastReturnCodesSharesService;
import ch.post.it.evoting.votingserver.orchestrator.voting.sendvote.ReturnCodesLCCShareContributionsService;
import ch.post.it.evoting.votingserver.orchestrator.voting.sendvote.ReturnCodesPartialDecryptContributionsService;

@DisplayName("OrchestratorFacade calling")
class OrchestratorFacadeTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final GqGroup GQ_GROUP = GroupTestData.getGqGroup();

	private static OrchestratorFacade orchestratorFacade;

	private ContextIds contextIds;

	@BeforeAll
	static void beforeAll() {
		final ElectionEventContextService electionEventContextService = mock(ElectionEventContextService.class);
		final SetupComponentPublicKeysService setupComponentPublicKeysService = mock(SetupComponentPublicKeysService.class);
		final LongVoteCastReturnCodesSharesService longVoteCastReturnCodesSharesService = mock(LongVoteCastReturnCodesSharesService.class);
		final ReturnCodesLCCShareContributionsService returnCodesLCCShareContributionsService = mock(ReturnCodesLCCShareContributionsService.class);
		final ReturnCodesPartialDecryptContributionsService returnCodesPartialDecryptContributionsService = mock(
				ReturnCodesPartialDecryptContributionsService.class);
		orchestratorFacade = new OrchestratorFacade(electionEventContextService, setupComponentPublicKeysService,
				longVoteCastReturnCodesSharesService, returnCodesLCCShareContributionsService, returnCodesPartialDecryptContributionsService);
	}

	@BeforeEach
	void setup() {
		final String electionEventId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String verificationCardSetId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String verificationCardId = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		contextIds = new ContextIds(electionEventId, verificationCardSetId, verificationCardId);
	}

	@DisplayName("getLongVoteCastReturnCodesContributions with null arguments throws a NullPointerException")
	@Test
	void getLongVoteCastReturnCodesContributionsWithNullArgumentsThrows() {
		final GqElement confirmationKey = new GqGroupGenerator(GQ_GROUP).genMember();
		assertThrows(NullPointerException.class, () -> orchestratorFacade.getLongVoteCastReturnCodesContributions(null, confirmationKey));
		assertThrows(NullPointerException.class, () -> orchestratorFacade.getLongVoteCastReturnCodesContributions(contextIds, null));
	}

	@DisplayName("getChoiceReturnCodesPartialDecryptContributions with null arguments throws a NullPointerException")
	@Test
	void getChoiceReturnCodesPartialDecryptContributionsWithNullArgumentsThrows() {
		final EncryptedVerifiableVote encryptedVerifiableVote = mock(EncryptedVerifiableVote.class);
		assertThrows(NullPointerException.class,
				() -> orchestratorFacade.getChoiceReturnCodesPartialDecryptContributions(null, encryptedVerifiableVote));
		assertThrows(NullPointerException.class, () -> orchestratorFacade.getChoiceReturnCodesPartialDecryptContributions(contextIds, null));
	}

	@DisplayName("getLongChoiceReturnCodesContributions with null arguments throws a NullPointerException")
	@Test
	void getLongChoiceReturnCodesContributionsWithNullArgumentsThrows() {
		final String electionEventId = contextIds.electionEventId();
		final String verificationCardSetId = contextIds.verificationCardSetId();
		final String verificationCardId = contextIds.verificationCardId();
		final CombinedControlComponentPartialDecryptPayload combinedControlComponentPartialDecryptPayload = mock(
				CombinedControlComponentPartialDecryptPayload.class);
		assertThrows(NullPointerException.class,
				() -> orchestratorFacade.getLongChoiceReturnCodesContributions(null, verificationCardSetId, verificationCardId,
						combinedControlComponentPartialDecryptPayload));
		assertThrows(NullPointerException.class,
				() -> orchestratorFacade.getLongChoiceReturnCodesContributions(electionEventId, null, verificationCardId,
						combinedControlComponentPartialDecryptPayload));
		assertThrows(NullPointerException.class,
				() -> orchestratorFacade.getLongChoiceReturnCodesContributions(electionEventId, verificationCardSetId, null,
						combinedControlComponentPartialDecryptPayload));
		assertThrows(NullPointerException.class,
				() -> orchestratorFacade.getLongChoiceReturnCodesContributions(electionEventId, verificationCardSetId, verificationCardId, null));
	}

	@DisplayName("uploadElectionEventContext with null arguments throws a NullPointerException")
	@Test
	void uploadElectionEventContextWithNullArgumentsThrows() {
		final ElectionEventContextPayload electionEventContextPayload = new ElectionEventContextPayload(GQ_GROUP, mock(ElectionEventContext.class));
		assertThrows(NullPointerException.class, () -> orchestratorFacade.uploadElectionEventContext(null, electionEventContextPayload));
		final String electionEventId = contextIds.electionEventId();
		assertThrows(NullPointerException.class, () -> orchestratorFacade.uploadElectionEventContext(electionEventId, null));
	}

	@DisplayName("uploadSetupComponentPublicKeys with null arguments throws a NullPointerException")
	@Test
	void uploadSetupComponentPublicKeysWithNullArgumentsThrows() {
		final SetupComponentPublicKeysPayload setupComponentPublicKeysPayload = new SetupComponentPublicKeysPayload(GQ_GROUP,
				contextIds.electionEventId(), mock(SetupComponentPublicKeys.class));
		assertThrows(NullPointerException.class, () -> orchestratorFacade.uploadSetupComponentPublicKeys(null, setupComponentPublicKeysPayload));
		final String electionEventId = contextIds.electionEventId();
		assertThrows(NullPointerException.class, () -> orchestratorFacade.uploadSetupComponentPublicKeys(electionEventId, null));
	}
}
