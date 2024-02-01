/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.tally.mixonline;

import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.SecureRandom;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;
import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.controlcomponent.service.BallotBoxService;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalFactory;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientKeyPair;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPrivateKey;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.mixnet.MixnetFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProofFactory;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ControlComponentVotesHashPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.generators.ControlComponentVotesHashPayloadGenerator;

/**
 * Tests of MixDecOnlineAlgorithm.
 */
@DisplayName("mixDecOnline with")
class MixDecOnlineAlgorithmTest {

	private static final SecureRandom RANDOM = new SecureRandom();
	private static final Random RANDOM_SERVICE = RandomFactory.createRandom();
	private static final GqGroup GQ_GROUP = GroupTestData.getLargeGqGroup();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();

	private BallotBoxService ballotBoxService;
	private int n;
	private int l;
	private int delta_max;
	private int delta_sup;
	private int nodeId;
	private String encryptedConfirmedVotesHash;
	private List<String> encryptedConfirmedVotesHashes;
	private MixDecOnlineAlgorithm mixDecOnlineAlgorithm;
	private MixDecOnlineContext mixDecOnlineContext;
	private MixDecOnlineInput mixDecOnlineInput;

	@BeforeEach
	void setup() {
		n = RANDOM.nextInt(4) + 2;
		l = RANDOM.nextInt(5) + 1;
		delta_max = l + RANDOM.nextInt(5);
		delta_sup = MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS + 1;
		nodeId = RANDOM.nextInt(4) + 1;
		ballotBoxService = mock(BallotBoxService.class);
		mixDecOnlineAlgorithm = new MixDecOnlineAlgorithm(ballotBoxService, ElGamalFactory.createElGamal(), MixnetFactory.createMixnet(), nodeId,
				ZeroKnowledgeProofFactory.createZeroKnowledgeProof());
		mixDecOnlineContext = generateMixDecryptContext(l);
		final List<ControlComponentVotesHashPayload> controlComponentVotesHashPayloads = ControlComponentVotesHashPayloadGenerator.generate(
				mixDecOnlineContext.getElectionEventId(), mixDecOnlineContext.getBallotBoxId());
		encryptedConfirmedVotesHash = controlComponentVotesHashPayloads.stream()
				.filter(payload -> payload.getNodeId() == nodeId)
				.map(ControlComponentVotesHashPayload::getEncryptedConfirmedVotesHash)
				.collect(MoreCollectors.onlyElement());
		encryptedConfirmedVotesHashes = controlComponentVotesHashPayloads.stream()
				.map(ControlComponentVotesHashPayload::getEncryptedConfirmedVotesHash)
				.toList();
		mixDecOnlineInput = generateMixDecryptInput(n, l, delta_max, nodeId, encryptedConfirmedVotesHash, encryptedConfirmedVotesHashes);
	}

	@Test
	@DisplayName("null arguments throws a NullPointerException")
	void mixDecOnlineWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> mixDecOnlineAlgorithm.mixDecOnline(null, mixDecOnlineInput));
		assertThrows(NullPointerException.class, () -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, null));
	}

	@Test
	@DisplayName("context with different group than input throws an IllegalArgumentException")
	void mixDecOnlineWithDifferentGroupThrows() {
		final GqGroup otherGroup = GroupTestData.getDifferentGqGroup(GQ_GROUP);
		final MixDecOnlineContext otherGroupContext = new MixDecOnlineContext.Builder()
				.setEncryptionGroup(otherGroup)
				.setElectionEventId(mixDecOnlineContext.getElectionEventId())
				.setBallotBoxId(mixDecOnlineContext.getBallotBoxId())
				.setNumberOfAllowedWriteInsPlusOne(mixDecOnlineContext.getNumberOfAllowedWriteInsPlusOne())
				.build();
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(otherGroupContext, mixDecOnlineInput));
		assertEquals("The context and input must have the same encryption group", Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("less than 2 partially decrypted votes throws an IllegalArgumentException")
	void mixDecOnlineWithLessThanTwoPartiallyEncryptedVotesThrows() {
		final MixDecOnlineInput badMixDecOnlineInput = generateMixDecryptInput(1, l, delta_max, nodeId, encryptedConfirmedVotesHash,
				encryptedConfirmedVotesHashes);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, badMixDecOnlineInput));
		assertEquals(String.format("There must be at least 2 partially decrypted votes. [N_c_hat: %s]",
				badMixDecOnlineInput.getPartiallyDecryptedVotes().size()), Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("the partially decrypted votes having an element size different from delta throws an IllegalArgumentException")
	void mixDecryptOnlineWithPartiallyDecryptedVotesBadPhiSizeThrows() {
		final MixDecOnlineInput badMixDecOnlineInput = generateMixDecryptInput(n, l + 1, delta_max, nodeId, encryptedConfirmedVotesHash,
				encryptedConfirmedVotesHashes);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, badMixDecOnlineInput));
		assertEquals(String.format(
						"The number of element of each partially decrypted vote must be the allowed number of write-ins + 1. [c_dec_j_minus_one_numberOfElements: %s, delta: %s]",
						badMixDecOnlineInput.getPartiallyDecryptedVotes().getElementSize(), mixDecOnlineContext.getNumberOfAllowedWriteInsPlusOne()),
				Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("the partially decrypted votes having an element size greater than delta_max throws an IllegalArgumentException")
	void mixDecryptOnlineWithPartiallyDecryptedVotesElementSizeGreaterThanDeltaThrows() {
		mixDecOnlineContext = generateMixDecryptContext(delta_max + 1);
		final MixDecOnlineInput badMixDecOnlineInput = generateMixDecryptInput(n, delta_max + 1, delta_max, nodeId, encryptedConfirmedVotesHash,
				encryptedConfirmedVotesHashes);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, badMixDecOnlineInput));
		assertEquals(
				String.format(
						"Each partially decrypted vote must not have more elements than the electoral board public key. [delta: %s, delta_max: %s]",
						badMixDecOnlineInput.getPartiallyDecryptedVotes().getElementSize(), badMixDecOnlineInput.getElectoralBoardPublicKey().size()),
				Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("delta_sup smaller than delta_max throws an IllegalArgumentException")
	void mixDecryptOnlineWithDeltaSupSmallerThanDeltaThrows() {
		final MixDecOnlineInput badMixDecOnlineInput = generateMixDecryptInput(n, l, delta_sup + 1, nodeId, encryptedConfirmedVotesHash,
				encryptedConfirmedVotesHashes);
		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, badMixDecOnlineInput));
		assertEquals(String.format(
						"The electoral board public key must not have more elements than the maximum supported number of write-ins + 1. [delta_max: %s, delta_sup: %s]",
						badMixDecOnlineInput.getElectoralBoardPublicKey().size(), delta_sup),
				Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("CCMj public key not corresponding to CCMj secret key throws an IllegalArgumentException")
	void mixDecOnlineWithBadCcmjKeyPairThrows() {
		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(GQ_GROUP);
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes = elGamalGenerator.genRandomCiphertextVector(n, l);
		final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey = elGamalGenerator.genRandomPrivateKey(delta_sup);
		final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys = Stream.generate(
						() -> elGamalGenerator.genRandomPublicKey(delta_sup))
				.limit(4)
				.collect(GroupVector.toGroupVector());
		final ElGamalMultiRecipientPublicKey electoralBoardPublicKey = elGamalGenerator.genRandomPublicKey(delta_max);

		final MixDecOnlineInput badMixDecOnlineInput = new MixDecOnlineInput.Builder()
				.setPartiallyDecryptedVotes(partiallyDecryptedVotes)
				.setCcmElectionPublicKeys(ccmElectionPublicKeys)
				.setElectoralBoardPublicKey(electoralBoardPublicKey)
				.setCcmjElectionSecretKey(ccmjElectionSecretKey)
				.setEncryptedConfirmedVotesHash(encryptedConfirmedVotesHash)
				.setEncryptedConfirmedVotesHashes(encryptedConfirmedVotesHashes)
				.build();

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, badMixDecOnlineInput));
		assertEquals("The public key of the reconstituted CCM_j election public key pair does not correspond to the given CCM_j election public key.",
				Throwables.getRootCause(exception).getMessage());
	}

	@Test
	@DisplayName("valid input does not throw")
	void mixDecryptOnlineWithValidInput() {
		final String ballotBoxId = mixDecOnlineContext.getBallotBoxId();
		when(ballotBoxService.isMixed(ballotBoxId)).thenReturn(false, true);
		mixDecOnlineAlgorithm.mixDecOnline(mixDecOnlineContext, mixDecOnlineInput);
		verify(ballotBoxService).setMixed(ballotBoxId);
		assertTrue(ballotBoxService.isMixed(ballotBoxId));
	}

	private MixDecOnlineContext generateMixDecryptContext(final int numberAllowedWriteInsPlusOne) {
		final String electionEventId = RANDOM_SERVICE.genRandomString(ID_LENGTH, base16Alphabet);
		final String ballotBoxId = RANDOM_SERVICE.genRandomString(ID_LENGTH, base16Alphabet);
		return new MixDecOnlineContext.Builder()
				.setEncryptionGroup(GQ_GROUP)
				.setElectionEventId(electionEventId)
				.setBallotBoxId(ballotBoxId)
				.setNumberOfAllowedWriteInsPlusOne(numberAllowedWriteInsPlusOne)
				.build();
	}

	/**
	 * Generates a MixDecryptInput object with a given number of partially decrypted votes.
	 *
	 * @param n the desired number of partially decrypted votes.
	 * @return a {@link MixDecOnlineInput}
	 */
	private MixDecOnlineInput generateMixDecryptInput(final int n, final int l, final int delta_max, final int nodeId,
			final String hvc_j, final List<String> hvc) {
		final ElGamalGenerator elGamalGenerator = new ElGamalGenerator(GQ_GROUP);
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes = elGamalGenerator.genRandomCiphertextVector(n, l);
		final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey = elGamalGenerator.genRandomPrivateKey(delta_max);
		final List<ElGamalMultiRecipientPublicKey> ccmElectionPublicKeys = Stream.generate(
				() -> elGamalGenerator.genRandomPublicKey(delta_max)).limit(4).collect(Collectors.toList());
		ccmElectionPublicKeys.set(nodeId - 1, ElGamalMultiRecipientKeyPair.from(ccmjElectionSecretKey, GQ_GROUP.getGenerator()).getPublicKey());
		final ElGamalMultiRecipientPublicKey electoralBoardPublicKey = elGamalGenerator.genRandomPublicKey(delta_max);

		return new MixDecOnlineInput.Builder()
				.setPartiallyDecryptedVotes(partiallyDecryptedVotes)
				.setCcmElectionPublicKeys(GroupVector.from(ccmElectionPublicKeys))
				.setElectoralBoardPublicKey(electoralBoardPublicKey)
				.setCcmjElectionSecretKey(ccmjElectionSecretKey)
				.setEncryptedConfirmedVotesHash(hvc_j)
				.setEncryptedConfirmedVotesHashes(hvc)
				.build();
	}
}
