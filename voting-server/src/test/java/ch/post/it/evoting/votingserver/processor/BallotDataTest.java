/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE16_ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.evotinglibraries.domain.election.Ballot;
import ch.post.it.evoting.evotinglibraries.domain.election.Contest;
import ch.post.it.evoting.evotinglibraries.domain.election.Identifier;

@DisplayName("BallotData calling")
class BallotDataTest {

	private static final Random RANDOM = RandomFactory.createRandom();

	private Ballot ballot;
	private String ballotTextJson;

	@BeforeEach
	void setup() {
		final String id = RANDOM.genRandomBase16String(BASE16_ID_LENGTH);
		final String defaultTitle = String.join("_", "ballot", RANDOM.genRandomBase64String(5));
		final String defaultDescription = String.join("_", "ballot", RANDOM.genRandomBase64String(5));
		final String alias = RANDOM.genRandomBase16String(5);
		final String status = RANDOM.genRandomBase16String(5);
		final Identifier electionEvent = new Identifier(RANDOM.genRandomBase16String(BASE16_ID_LENGTH));
		final Contest contest = mock(Contest.class);
		doReturn(RANDOM.genRandomBase16String(BASE16_ID_LENGTH)).when(contest).id();
		doReturn(RANDOM.genRandomBase64String(5)).when(contest).alias();
		final List<Contest> contests = List.of(contest);
		ballot = new Ballot(id, defaultTitle, defaultDescription, alias, status, electionEvent, contests);
		ballotTextJson = RANDOM.genRandomBase64String(100);
	}

	@DisplayName("constructor with null arguments throws a NullPointerException")
	@Test
	void constructWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> new BallotData(null, ballotTextJson));
		assertThrows(NullPointerException.class, () -> new BallotData(ballot, null));
	}

	@DisplayName("constructor with valid arguments creates BallotData")
	@Test
	void constructWithValidArgumentsCreates() {
		final BallotData ballotData = assertDoesNotThrow(() -> new BallotData(ballot, ballotTextJson));
		assertEquals(ballot, ballotData.ballot());
		assertEquals(ballotTextJson, ballotData.ballotTextsJson());
	}
}
