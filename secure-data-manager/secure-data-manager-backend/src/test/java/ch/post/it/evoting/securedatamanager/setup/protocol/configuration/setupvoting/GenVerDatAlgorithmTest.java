/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.protocol.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement.PrimeGqElementFactory;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.securedatamanager.shared.domain.VerificationCardSet;
import ch.post.it.evoting.securedatamanager.shared.service.VotingCardSetServiceTestBase;

/**
 * Tests of GenVerDatAlgorithm.
 */
@DisplayName("GenVerDatAlgorithm")
@ExtendWith(MockitoExtension.class)
class GenVerDatAlgorithmTest extends VotingCardSetServiceTestBase {

	private static final Random random = RandomFactory.createRandom();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();
	private static VerificationCardSet verificationCardSet;
	private static ElGamalMultiRecipientPublicKey setupPublicKey;
	private static GroupVector<PrimeGqElement, GqGroup> encodedVotingOptions;
	@InjectMocks
	private GenVerDatAlgorithm genVerDatAlgorithm;

	@Test
	@DisplayName("correctly orders allow list")
	void orderAllowList() {
		final List<String> allowList = asList("fm9i32f", "9sdfjl==", "as2sdf", "77sdfk");

		genVerDatAlgorithm.order(allowList);

		final List<String> expectedOrder = asList("77sdfk", "9sdfjl==", "as2sdf", "fm9i32f");
		assertEquals(expectedOrder, allowList);
	}

	@BeforeAll
	static void setup() {
		final GqGroup gqGroup = GroupTestData.getGroupP59();

		final PrimeGqElement five = PrimeGqElementFactory.fromValue(5, gqGroup);
		final PrimeGqElement seven = PrimeGqElementFactory.fromValue(7, gqGroup);
		final PrimeGqElement seventeen = PrimeGqElementFactory.fromValue(17, gqGroup);
		encodedVotingOptions = GroupVector.of(five, seven, seventeen);

		final String adminBoardId = random.genRandomString(ID_LENGTH, base16Alphabet);
		final String ballotBoxId = random.genRandomString(ID_LENGTH, base16Alphabet);
		final String electionEventId = random.genRandomString(ID_LENGTH, base16Alphabet);
		final String verificationCardSetId = random.genRandomString(ID_LENGTH, base16Alphabet);
		final String votingCardSetId = random.genRandomString(ID_LENGTH, base16Alphabet);
		verificationCardSet = new VerificationCardSet(adminBoardId, ballotBoxId, electionEventId, verificationCardSetId,
				votingCardSetId);

		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(gqGroup);
		setupPublicKey = elGamalGenerator.genRandomPublicKey(2);

	}

	@Test
	@DisplayName("calling genVerDat with encoded voting option greater than secret key size throws IllegalArgumentException")
	void generatorEncodedVotingOptionGreaterSecretKesThrows() {

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> genVerDatAlgorithm.genVerDat(2, encodedVotingOptions, verificationCardSet, setupPublicKey));
		assertEquals("The number of voting options must be smaller than or equal to the setup public key length.",
				Throwables.getRootCause(exception).getMessage());
	}
}
