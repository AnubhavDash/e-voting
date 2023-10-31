/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.tally.mixonline;

import static ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTableUtils.genPrimesMappingTable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import ch.post.it.evoting.controlcomponent.BallotBoxEntity;
import ch.post.it.evoting.controlcomponent.VerificationCardSetEntity;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTable;

class BallotBoxEntityTest {

	private static final Random RANDOM_SERVICE = RandomFactory.createRandom();

	@Test
	void constructWithoutParametersDoesNotThrow() {
		final BallotBoxEntity ballotBoxEntity = new BallotBoxEntity();
		assertFalse(ballotBoxEntity.isMixed());
		assertFalse(ballotBoxEntity.isTestBallotBox());
	}

	@Test
	void constructWithValidParametersDoesNotThrow() {
		final String ballotBoxId = RANDOM_SERVICE.genRandomBase16String(32)
				.toLowerCase(Locale.ENGLISH);
		final VerificationCardSetEntity verificationCardSetEntity = new VerificationCardSetEntity();

		final GqGroup encryptionGroup = GroupTestData.getLargeGqGroup();

		final PrimesMappingTable primesMappingTable = genPrimesMappingTable(encryptionGroup, 2);

		final List<String> ciSelections = List.of(primesMappingTable.getCiVotingOptions().get(0));

		final BallotBoxEntity ballotBoxEntity = new BallotBoxEntity.Builder()
				.setBallotBoxId(ballotBoxId)
				.setVerificationCardSetEntity(verificationCardSetEntity)
				.setTestBallotBox(true)
				.setNumberOfWriteInsPlusOne(1)
				.setNumberOfVotingCards(10).setGracePeriod(900)
				.setPrimesMappingTable(primesMappingTable)
				.setCiSelections(ciSelections)
				.setListOfWriteInOptions(new byte[] { 5, 17, 31, 43 }).build();
		assertEquals(ballotBoxId, ballotBoxEntity.getBallotBoxId());
		assertEquals(verificationCardSetEntity, ballotBoxEntity.getVerificationCardSetEntity());
		assertFalse(ballotBoxEntity.isMixed());
		assertTrue(ballotBoxEntity.isTestBallotBox());
	}
}