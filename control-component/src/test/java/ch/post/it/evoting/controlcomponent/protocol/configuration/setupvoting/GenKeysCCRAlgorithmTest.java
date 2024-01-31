/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_SUPPORTED_NUMBER_OF_SELECTIONS;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProofFactory;
import ch.post.it.evoting.evotinglibraries.domain.validations.FailedValidationException;

@DisplayName("A GenKeysCCRAlgorithm")
class GenKeysCCRAlgorithmTest {

	private static final int PSI_SUP = MAXIMUM_SUPPORTED_NUMBER_OF_SELECTIONS;
	private static final int PSI_MAX = RandomFactory.createRandom().genRandomInteger(PSI_SUP - 1) + 1;
	private static final int NODE_ID = 1;
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();
	private static final String ELECTION_EVENT_ID = RandomFactory.createRandom().genRandomString(ID_LENGTH, base16Alphabet);

	private static GqGroup encryptionGroup;
	private static GenKeysCCRAlgorithm genKeysCCRAlgorithm;

	@BeforeAll
	static void setUpAll() {
		final ZeroKnowledgeProof zeroKnowledgeProof = ZeroKnowledgeProofFactory.createZeroKnowledgeProof();
		genKeysCCRAlgorithm = new GenKeysCCRAlgorithm(NODE_ID, RandomFactory.createRandom(), zeroKnowledgeProof);
		encryptionGroup = GroupTestData.getLargeGqGroup();
	}

	@Test
	@DisplayName("valid parameter does not throw")
	void validParamDoesNotThrow() {
		assertDoesNotThrow(() -> genKeysCCRAlgorithm.genKeysCCR(encryptionGroup, ELECTION_EVENT_ID, PSI_MAX));
	}

	@Test
	@DisplayName("null encryption group throws NullPointerException")
	void nullEncryptionGroupThrows() {
		assertThrows(NullPointerException.class, () -> genKeysCCRAlgorithm.genKeysCCR(null, ELECTION_EVENT_ID, PSI_MAX));
	}

	@Test
	@DisplayName("invalid election event id throws FailedValidationException")
	void invalidElectionEventId() {
		assertThrows(FailedValidationException.class, () -> genKeysCCRAlgorithm.genKeysCCR(encryptionGroup, "123", PSI_MAX));
	}

	@Test
	@DisplayName("null maximum number of selections throws IllegalArgumentException")
	void nullMaximumNumberOfSelectionsThrows() {
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> genKeysCCRAlgorithm.genKeysCCR(encryptionGroup, ELECTION_EVENT_ID, 0));
		final String message = String.format("The maximum number of selections must be strictly positive. [psi_max: %s]", 0);
		assertEquals(message, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("negative maximum number of selections throws IllegalArgumentException")
	void negativeMaximumNumberOfSelectionsThrows() {
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> genKeysCCRAlgorithm.genKeysCCR(encryptionGroup, ELECTION_EVENT_ID, -2));
		final String message = String.format("The maximum number of selections must be strictly positive. [psi_max: %s]", -2);
		assertEquals(message, Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("too big maximum number of selections throws IllegalArgumentException")
	void tooBigMaximumNumberOfSelectionsThrows() {
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> genKeysCCRAlgorithm.genKeysCCR(encryptionGroup, ELECTION_EVENT_ID, PSI_SUP + 1));
		final String message = String.format(
				"The maximum number of selections must be smaller or equal to the maximum supported number of selections. [psi_max: %s, psi_sup: %s]",
				PSI_SUP + 1, PSI_SUP);
		assertEquals(message, Throwables.getRootCause(exception).getMessage());
	}

}
