/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setuptally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientKeyPair.genKeyPair;
import static ch.post.it.evoting.cryptoprimitives.utils.ConversionService.integerToString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigInteger;
import java.nio.CharBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;

import com.google.common.collect.ImmutableList;

import ch.post.it.evoting.cryptoprimitives.domain.VotingOptionsConstants;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientKeyPair;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalService;
import ch.post.it.evoting.cryptoprimitives.hashing.HashService;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableBigInteger;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.RandomService;
import ch.post.it.evoting.cryptoprimitives.math.ZqElement;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.SchnorrProof;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.ZeroKnowledgeProof;

/**
 * Implements the SetupTallyEB algorithm.
 */
@Service
public class SetupTallyEBService {

	private static final int MU = VotingOptionsConstants.MAXIMUM_NUMBER_OF_WRITE_IN_OPTIONS + 1;
	private static final String SETUP_TALLY_CCM = "SetupTallyCCM";
	private final HashService hashService;
	private final RandomService randomService;
	private final ElGamalService elGamalService;
	private final ZeroKnowledgeProof zeroKnowledgeProofService;

	public SetupTallyEBService(final HashService hashService, final RandomService randomService, final ElGamalService elGamalService,
			final ZeroKnowledgeProof zeroKnowledgeProofService) {
		this.hashService = hashService;
		this.randomService = randomService;
		this.elGamalService = elGamalService;
		this.zeroKnowledgeProofService = zeroKnowledgeProofService;
	}

	/**
	 * Generates the last key pair (electoral board key pair (EB<sub>pk</sub>, EB<sub>sk</sub>)) and combines the CCM's public keys to yield the
	 * election public key (EL<sub>pk</sub>).
	 *
	 * @param input           the {@link SetupTallyEBInput} containing all needed inputs. Non-null.
	 * @param electionEventId ee, the identifier of the election event. Must be non-null and a valid UUID.
	 * @return the election public key and the electoral board key pair encapsulated in a {@link SetupTallyEBOutput}.
	 * @throws NullPointerException     if the input parameter or the {@code electionEventId} is null.
	 * @throws IllegalArgumentException if
	 *                                  <ul>
	 *                                      <li>δ is not smaller or equal to μ.</li>
	 *                                      <li>k is not greater or equal to 2.</li>
	 *                                  </ul>
	 */
	@SuppressWarnings("java:S117")
	public SetupTallyEBOutput setupTallyEB(final SetupTallyEBInput input, final String electionEventId) {
		checkNotNull(input);

		// Context.
		final GqGroup group = input.getGroup();
		final BigInteger q = group.getQ();
		final String ee = validateUUID(electionEventId);

		// Variables.
		final ElGamalMultiRecipientPublicKey EL_pk_1 = input.getCcmElectionPublicKey1();
		final ElGamalMultiRecipientPublicKey EL_pk_2 = input.getCcmElectionPublicKey2();
		final ElGamalMultiRecipientPublicKey EL_pk_3 = input.getCcmElectionPublicKey3();
		final ElGamalMultiRecipientPublicKey EL_pk_4 = input.getCcmElectionPublicKey4();
		final GroupVector<GroupVector<SchnorrProof, ZqGroup>, ZqGroup> pi_EL_pk = input.getSchnorrProofs();
		final int delta = input.getMaxWriteInsInAllVerificationCardSets() + 1;
		final HashableList PW = input.electoralBoardMembersPasswords.stream()
				.map(PW_i -> HashableString.from(Arrays.toString(PW_i)))
				.collect(HashableList.toHashableList());
		final int k = PW.toHashableForm().size();

		// Require.
		checkArgument(delta <= MU, "Requires delta <= mu.");
		checkArgument(k >= 2, "Requires k >= 2.");

		// Operation.
		// Generate the electoral board key pair until the electoral board secrets are implemented
		final ElGamalMultiRecipientKeyPair electoralBoardKeyPair = genKeyPair(group, delta, randomService);

		final ElGamalMultiRecipientPublicKey EL_pk_1_prime = new ElGamalMultiRecipientPublicKey(EL_pk_1.getKeyElements().subList(0, delta));
		final ElGamalMultiRecipientPublicKey EL_pk_2_prime = new ElGamalMultiRecipientPublicKey(EL_pk_2.getKeyElements().subList(0, delta));
		final ElGamalMultiRecipientPublicKey EL_pk_3_prime = new ElGamalMultiRecipientPublicKey(EL_pk_3.getKeyElements().subList(0, delta));
		final ElGamalMultiRecipientPublicKey EL_pk_4_prime = new ElGamalMultiRecipientPublicKey(EL_pk_4.getKeyElements().subList(0, delta));

		final List<String> i_aux_1 = Arrays.asList(ee, SETUP_TALLY_CCM, integerToString(1));
		final List<String> i_aux_2 = Arrays.asList(ee, SETUP_TALLY_CCM, integerToString(2));
		final List<String> i_aux_3 = Arrays.asList(ee, SETUP_TALLY_CCM, integerToString(3));
		final List<String> i_aux_4 = Arrays.asList(ee, SETUP_TALLY_CCM, integerToString(4));

		final GroupVector<SchnorrProof, ZqGroup> pi_EL_pk_1 = pi_EL_pk.get(0);
		final GroupVector<SchnorrProof, ZqGroup> pi_EL_pk_2 = pi_EL_pk.get(1);
		final GroupVector<SchnorrProof, ZqGroup> pi_EL_pk_3 = pi_EL_pk.get(2);
		final GroupVector<SchnorrProof, ZqGroup> pi_EL_pk_4 = pi_EL_pk.get(3);

		final List<GqElement> gqElements = new ArrayList<>();
		for (int i = 0; i < delta; i++) {
			zeroKnowledgeProofService.verifySchnorrProof(pi_EL_pk_1.get(i), EL_pk_1_prime.get(i), i_aux_1);
			zeroKnowledgeProofService.verifySchnorrProof(pi_EL_pk_2.get(i), EL_pk_2_prime.get(i), i_aux_2);
			zeroKnowledgeProofService.verifySchnorrProof(pi_EL_pk_3.get(i), EL_pk_3_prime.get(i), i_aux_3);
			zeroKnowledgeProofService.verifySchnorrProof(pi_EL_pk_4.get(i), EL_pk_4_prime.get(i), i_aux_4);

			final ZqElement EB_sk_i = hashService.recursiveHashToZq(q,
					(HashableList.of(HashableString.from("ElectoralBoardSecretKey"), HashableString.from(electionEventId),
							HashableBigInteger.from(BigInteger.valueOf(i)), PW)));
			final GqElement EB_pk_i = group.getGenerator().exponentiate(EB_sk_i);
			gqElements.add(EB_pk_i);
		}

		// Use the EB_pk from the generated electoral board key pair until the electoral board secrets are implemented
		final ElGamalMultiRecipientPublicKey EB_pk = new ElGamalMultiRecipientPublicKey(gqElements);
		final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> EL_pk_prime_vector = GroupVector.of(EL_pk_1_prime, EL_pk_2_prime, EL_pk_3_prime,
				EL_pk_4_prime, electoralBoardKeyPair.getPublicKey());
		final ElGamalMultiRecipientPublicKey EL_pk = elGamalService.combinePublicKeys(EL_pk_prime_vector);

		// Output.
		return new SetupTallyEBOutput(EL_pk, electoralBoardKeyPair);
	}

	/**
	 * Regroups the inputs needed by the SetupTallyEB algorithm. The inputs are :
	 * <ul>
	 * <li>EL<sub>pk,1</sub>, EL<sub>pk,2</sub> and EL<sub>pk,3</sub>, the CCM election public keys.</li>
	 * <li>δ - 1, the maximum number of write-ins in all verification card sets.</li>
	 * </ul>
	 */
	public static class SetupTallyEBInput {
		private final ElGamalMultiRecipientPublicKey ccmElectionPublicKey1;
		private final ElGamalMultiRecipientPublicKey ccmElectionPublicKey2;
		private final ElGamalMultiRecipientPublicKey ccmElectionPublicKey3;
		private final ElGamalMultiRecipientPublicKey ccmElectionPublicKey4;
		private final GroupVector<GroupVector<SchnorrProof, ZqGroup>, ZqGroup> schnorrProofs;
		private final int maxWriteInsInAllVerificationCardSets;
		private final ImmutableList<char[]> electoralBoardMembersPasswords;

		/**
		 * Constructor for a SetupTallyEBInput.
		 *
		 * @param ccmElectionPublicKeys                (EL<sub>pk,1</sub>, EL<sub>pk,2</sub>, EL<sub>pk,3</sub>, EL<sub>pk,4</sub>), the CCM election
		 *                                             public keys as a {@link GroupVector}. Non-null.
		 * @param schnorrProofs                        π<sub>EL<sub>pk, j</sub></sub> , the schnorr proofs as a {@link GroupVector}. Non-null.
		 * @param maxWriteInsInAllVerificationCardSets δ - 1, the maximum number of write-ins in all verification card sets. Non-negative.
		 * @param electoralBoardMembersPasswords       (PW<sub>0</sub>, ... , PW<sub>k-1</sub>), the passwords of k electoral board members. Non-null.
		 *                                             Each password must be at least 12 characters long, must contain at least one upper case letter,
		 *                                             one lower case letter, one special character and one digit.
		 * @throws NullPointerException     if the CCM election public keys input parameter is null.
		 * @throws IllegalArgumentException if
		 *                                  <ul>
		 *                                      <li>there are not exactly 4 CCM election public keys provided in the ccmElectionPublicKeys vector.</li>
		 *                                      <li>EL<sub>pk,1</sub>, EL<sub>pk,2</sub> and EL<sub>pk,3</sub> are not of size μ.</li>
		 *                                      <li>δ is strictly negative.</li>
		 *                                      <li>k is strictly smaller than 2.</li>
		 *                                      <li>the passwords do not fulfill the policy.</li>
		 *                                  </ul>
		 */
		public SetupTallyEBInput(final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys,
				final GroupVector<GroupVector<SchnorrProof, ZqGroup>, ZqGroup> schnorrProofs,
				final int maxWriteInsInAllVerificationCardSets,
				final ImmutableList<char[]> electoralBoardMembersPasswords) {
			checkNotNull(ccmElectionPublicKeys);
			checkNotNull(schnorrProofs);
			checkNotNull(electoralBoardMembersPasswords);
			checkArgument(ccmElectionPublicKeys.size() == 4, "There must be exactly 3 CCM election public keys.");
			checkArgument(ccmElectionPublicKeys.get(0).size() == MU, "The CCM election public keys must all be of size mu.");
			checkArgument(maxWriteInsInAllVerificationCardSets >= 0,
					"The maximum number of write-ins in all verification card sets must be a non-negative number.");
			checkArgument(electoralBoardMembersPasswords.size() >= 2, "There must be at least 2 electoral board members.");
			checkArgument(electoralBoardMembersPasswords.stream().allMatch(pw -> pw.length >= 12), "The passwords must be at least of size 12.");
			checkArgument(electoralBoardMembersPasswords.stream()
							.allMatch(pw -> CharBuffer.wrap(pw).chars().anyMatch(c -> Character.isAlphabetic(c) && Character.isUpperCase(c))),
					"The passwords must contain at least one upper case letter.");
			checkArgument(electoralBoardMembersPasswords.stream()
							.allMatch(pw -> CharBuffer.wrap(pw).chars().anyMatch(c -> Character.isAlphabetic(c) && Character.isLowerCase(c))),
					"The passwords must contain at least one lower case letter.");
			checkArgument(electoralBoardMembersPasswords.stream()
							.allMatch(pw -> CharBuffer.wrap(pw).chars().anyMatch(c -> String.valueOf((char) c).matches("[^A-Za-z0-9]"))),
					"The passwords must contain at least one special character.");
			checkArgument(electoralBoardMembersPasswords.stream().allMatch(pw -> CharBuffer.wrap(pw).chars().anyMatch(Character::isDigit)),
					"The passwords must contain at least one digit.");

			this.ccmElectionPublicKey1 = ccmElectionPublicKeys.get(0);
			this.ccmElectionPublicKey2 = ccmElectionPublicKeys.get(1);
			this.ccmElectionPublicKey3 = ccmElectionPublicKeys.get(2);
			this.ccmElectionPublicKey4 = ccmElectionPublicKeys.get(3);
			this.schnorrProofs = schnorrProofs;
			this.maxWriteInsInAllVerificationCardSets = maxWriteInsInAllVerificationCardSets;
			this.electoralBoardMembersPasswords = electoralBoardMembersPasswords;
		}

		public ElGamalMultiRecipientPublicKey getCcmElectionPublicKey1() {
			return this.ccmElectionPublicKey1;
		}

		public ElGamalMultiRecipientPublicKey getCcmElectionPublicKey2() {
			return this.ccmElectionPublicKey2;
		}

		public ElGamalMultiRecipientPublicKey getCcmElectionPublicKey3() {
			return this.ccmElectionPublicKey3;
		}

		public ElGamalMultiRecipientPublicKey getCcmElectionPublicKey4() {
			return ccmElectionPublicKey4;
		}

		public final GroupVector<GroupVector<SchnorrProof, ZqGroup>, ZqGroup> getSchnorrProofs() {
			return schnorrProofs;
		}

		public int getMaxWriteInsInAllVerificationCardSets() {
			return this.maxWriteInsInAllVerificationCardSets;
		}

		public GqGroup getGroup() {
			return this.ccmElectionPublicKey1.getGroup();
		}

		public ImmutableList<char[]> getElectoralBoardMembersPasswords() {
			return this.electoralBoardMembersPasswords;
		}
	}

	/**
	 * Regroups the outputs of the SetupTallyEB algorithm. The outputs are :
	 * <ul>
	 * <li>EL<sub>pk</sub>, the election public key.</li>
	 * <li>(EB<sub>pk</sub>, EB<sub>sk</sub>), the electoral board key pair.</li>
	 * </ul>
	 */
	public static class SetupTallyEBOutput {
		private final ElGamalMultiRecipientPublicKey electionPublicKey;
		private final ElGamalMultiRecipientKeyPair electoralBoardKeyPair;

		/**
		 * Constructor for a SetupTallyEBOutput.
		 *
		 * @param electionPublicKey     EL<sub>pk</sub>, the election public key. Non-null.
		 * @param electoralBoardKeyPair (EB<sub>pk</sub>, EB<sub>sk</sub>), the electoral board key pair. Non-null.
		 * @throws NullPointerException     if any of the input parameters is null.
		 * @throws IllegalArgumentException if
		 *                                  <ul>
		 *                                      <li>the election public key has not the same size as the electoral board keys.</li>
		 *                                      <li>the election public key has not the same group as the electoral board keys.</li>
		 *                                  </ul>
		 */
		SetupTallyEBOutput(final ElGamalMultiRecipientPublicKey electionPublicKey, final ElGamalMultiRecipientKeyPair electoralBoardKeyPair) {
			checkNotNull(electionPublicKey);
			checkNotNull(electoralBoardKeyPair);
			checkArgument(electionPublicKey.size() == electoralBoardKeyPair.size(),
					"The election public key and the electoral board keys must be of same size.");
			checkArgument(electionPublicKey.getGroup().equals(electoralBoardKeyPair.getGroup()),
					"The election public key and the electoral board keys must have the same group.");

			this.electionPublicKey = electionPublicKey;
			this.electoralBoardKeyPair = electoralBoardKeyPair;
		}

		public ElGamalMultiRecipientPublicKey getElectionPublicKey() {
			return this.electionPublicKey;
		}

		public ElGamalMultiRecipientKeyPair getElectoralBoardKeyPair() {
			return this.electoralBoardKeyPair;
		}
	}

}
