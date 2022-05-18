/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setuptally;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import com.google.common.collect.ImmutableList;

import ch.post.it.evoting.cryptoprimitives.domain.VotingOptionsConstants;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientKeyPair;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalService;
import ch.post.it.evoting.cryptoprimitives.hashing.HashService;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.RandomService;
import ch.post.it.evoting.cryptoprimitives.math.ZqElement;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.GqGroupGenerator;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.SchnorrProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProofService;

@DisplayName("A SetupTallyEBService calling setupTallyEB with")
class SetupTallyEBServiceTest {
	private static final int MU = VotingOptionsConstants.MAXIMUM_NUMBER_OF_WRITE_IN_OPTIONS + 1;
	private static final int MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS = 1;
	private static final int DELTA = MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS + 1;
	private static final ImmutableList<char[]> PW = Stream.of("Password_EB1_2".toCharArray(), "Password_EB2_2".toCharArray())
			.collect(ImmutableList.toImmutableList());

	private static final String electionEventId = "b5f8fddd30234a12bb3b544af46d4fc4";
	private static SetupTallyEBService setupTallyEBService;
	private static GqGroup gqGroup;
	private static GqGroupGenerator gqGroupGenerator;
	private static GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys;
	private static ZqGroup zqGroup;
	private static ZqElement e;
	private static ZqElement z;
	private static GroupVector<GroupVector<SchnorrProof, ZqGroup>, ZqGroup> schnorrProofs;

	@BeforeAll
	static void setUpAll() {
		setupTallyEBService = new SetupTallyEBService(HashService.getInstance(), new RandomService(), new ElGamalService(),
				new ZeroKnowledgeProofService());
		gqGroup = GroupTestData.getLargeGqGroup();
		gqGroupGenerator = new GqGroupGenerator(gqGroup);

		final ElGamalMultiRecipientPublicKey ccmElectionPublicKey1 =
				new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
		final ElGamalMultiRecipientPublicKey ccmElectionPublicKey2 =
				new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
		final ElGamalMultiRecipientPublicKey ccmElectionPublicKey3 =
				new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
		final ElGamalMultiRecipientPublicKey ccmElectionPublicKey4 =
				new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));

		ccmElectionPublicKeys = GroupVector.of(ccmElectionPublicKey1, ccmElectionPublicKey2, ccmElectionPublicKey3, ccmElectionPublicKey4);

		zqGroup = ZqGroup.sameOrderAs(gqGroup);
		e = ZqElement.create(2, zqGroup);
		z = ZqElement.create(2, zqGroup);
		final SchnorrProof schnorrProof = new SchnorrProof(e, z);

		final GroupVector<SchnorrProof, ZqGroup> schnorrProofCopies = Collections.nCopies(4, schnorrProof).stream()
				.collect(GroupVector.toGroupVector());

		schnorrProofs = Collections.nCopies(5, schnorrProofCopies).stream()
				.collect(GroupVector.toGroupVector());
	}

	@Test
	@DisplayName("a valid SetupTallyEBInput does not throw any Exception.")
	void validParamDoesNotThrow() {

		final SetupTallyEBService.SetupTallyEBInput input =
				new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW);

		assertDoesNotThrow(() -> setupTallyEBService.setupTallyEB(input, electionEventId));
	}

	@Test
	@DisplayName("a valid SetupTallyEBInput returns a non-null SetupTallyEBOutput with expected content.")
	void nonNullOutput() {
		final SetupTallyEBService.SetupTallyEBInput input =
				new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW);

		final SetupTallyEBService.SetupTallyEBOutput output = setupTallyEBService.setupTallyEB(input, electionEventId);
		final ElGamalMultiRecipientPublicKey electionPublicKey = output.getElectionPublicKey();
		final ElGamalMultiRecipientKeyPair electoralBoardKeyPair = output.getElectoralBoardKeyPair();

		assertNotNull(output);
		assertNotNull(electoralBoardKeyPair);
		assertEquals(DELTA, electionPublicKey.size());
		assertEquals(DELTA, electoralBoardKeyPair.getPrivateKey().size());
	}

	@Test
	@DisplayName("a null SetupTallyEBInput throws a NullPointerException.")
	void nullParamThrowsANullPointer() {
		assertThrows(NullPointerException.class, () -> setupTallyEBService.setupTallyEB(null, electionEventId));
	}

	@Nested
	@DisplayName("a SetupTallyEBInput built with")
	@TestInstance(TestInstance.Lifecycle.PER_CLASS)
	class SetupTallyEBInputTest {

		@Test
		@DisplayName("null election public keys throws a NullPointerException.")
		void nullEPKThrowsANullPointer() {
			assertThrows(NullPointerException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(null, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW));
		}

		@Test
		@DisplayName("election public keys of size different than μ throws an IllegalArgumentException.")
		void nonValidSizeEPKThrowsAnIllegalArgument() {

			final GqGroup otherGqGroup = GroupTestData.getDifferentGqGroup(gqGroup);
			final GqGroupGenerator otherGqGroupGenerator = new GqGroupGenerator(otherGqGroup);
			final int otherSize = MU + 1;

			final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeysOtherSize = GroupVector.of(
					new ElGamalMultiRecipientPublicKey(otherGqGroupGenerator.genRandomGqElementVector(otherSize)),
					new ElGamalMultiRecipientPublicKey(otherGqGroupGenerator.genRandomGqElementVector(otherSize)),
					new ElGamalMultiRecipientPublicKey(otherGqGroupGenerator.genRandomGqElementVector(otherSize)));

			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeysOtherSize, schnorrProofs,
							MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW));
		}

		@Test
		@DisplayName("a number election public keys different than 4 throws an IllegalArgumentException.")
		void nonValidNumberOfEPKThrowsAnIllegalArgument() {

			final ElGamalMultiRecipientPublicKey ccmElectionPublicKey1 =
					new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
			final ElGamalMultiRecipientPublicKey ccmElectionPublicKey2 =
					new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
			final ElGamalMultiRecipientPublicKey ccmElectionPublicKey3 =
					new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
			final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> smallCcmElectionPublicKeys =
					GroupVector.of(ccmElectionPublicKey1, ccmElectionPublicKey2, ccmElectionPublicKey3);

			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(smallCcmElectionPublicKeys, schnorrProofs,
							MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW));

			final ElGamalMultiRecipientPublicKey ccmElectionPublicKey4 =
					new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));
			final ElGamalMultiRecipientPublicKey ccmElectionPublicKey5 =
					new ElGamalMultiRecipientPublicKey(gqGroupGenerator.genRandomGqElementVector(MU));

			final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> bigCcmElectionPublicKeys =
					GroupVector.of(ccmElectionPublicKey1, ccmElectionPublicKey2, ccmElectionPublicKey3, ccmElectionPublicKey4, ccmElectionPublicKey5);

			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(bigCcmElectionPublicKeys, schnorrProofs,
							MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, PW));
		}

		@Test
		@DisplayName("a negative maximum number of write-ins in all verification card sets throws an IllegalArgumentException.")
		void nonValidMaxThrowsAnIllegalArgument() {

			final int nonValidMaxWriteInsInAllVerificationCardSets = -1;

			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs,
							nonValidMaxWriteInsInAllVerificationCardSets, PW));
		}

		@Test
		@DisplayName("a null list of passwords of k electoral board members throws a NullPointerException.")
		void nullPasswordsThrowsANullPointer() {
			assertThrows(NullPointerException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs,
							MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, null));
		}

		@Test
		@DisplayName("less than 2 electoral board members throws an IllegalArgumentException.")
		void nonValidNumberOfElectoralBoardMembersThrowsAnIllegalArgument() {
			final ImmutableList<char[]> nonValidK = ImmutableList.builder().add("Password_EB1_2".toCharArray()).build()
					.stream().map(char[].class::cast).collect(ImmutableList.toImmutableList());

			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs,
							MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS, nonValidK));
		}

		@Test
		@DisplayName("a null list of passwords of k electoral board members throws an IllegalArgumentException.")
		void nonValidPasswordsThrowsAnIllegalArgument() {
			final ImmutableList<char[]> smallSizePW = Stream.of("PW1_small".toCharArray(), "Password_EB2_2".toCharArray())
					.collect(ImmutableList.toImmutableList());
			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS,
							smallSizePW));

			final ImmutableList<char[]> noUpperCasePW = Stream.of("password_eb1_nouppercase".toCharArray(), "Password_EB2_2".toCharArray())
					.collect(ImmutableList.toImmutableList());
			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS,
							noUpperCasePW));

			final ImmutableList<char[]> noLowerPW = Stream.of("PASSWORD_EB1_NOLOWERCASE".toCharArray(), "Password_EB2_2".toCharArray())
					.collect(ImmutableList.toImmutableList());
			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS,
							noLowerPW));

			final ImmutableList<char[]> noSpecialCharPW = Stream.of("PasswordEB1NoSpecialChar".toCharArray(), "Password_EB2_2".toCharArray())
					.collect(ImmutableList.toImmutableList());
			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS,
							noSpecialCharPW));

			final ImmutableList<char[]> noDigitPW = Stream.of("Password_EB_NoDigit".toCharArray(), "Password_EB2_2".toCharArray())
					.collect(ImmutableList.toImmutableList());
			assertThrows(IllegalArgumentException.class,
					() -> new SetupTallyEBService.SetupTallyEBInput(ccmElectionPublicKeys, schnorrProofs, MAX_WRITE_INS_IN_ALL_VERIFICATION_CARD_SETS,
							noDigitPW));
		}
	}

}
