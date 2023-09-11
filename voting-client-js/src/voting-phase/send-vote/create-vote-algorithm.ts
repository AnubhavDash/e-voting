/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { Vote } from "./send-vote.types";
import { GqGroup } from "crypto-primitives-ts/lib/esm/math/gq_group";
import { ZqGroup } from "crypto-primitives-ts/lib/esm/math/zq_group";
import { GqElement } from "crypto-primitives-ts/lib/esm/math/gq_element";
import { ZqElement } from "crypto-primitives-ts/lib/esm/math/zq_element";
import { GroupVector } from "crypto-primitives-ts/lib/esm/group_vector";
import { RandomService } from "crypto-primitives-ts/lib/esm/math/random_service";
import { EncodeWriteIns } from "../../write-ins/encode-write-ins.algorithm";
import { PrimeGqElement } from "crypto-primitives-ts/lib/esm/math/prime_gq_element";
import { integerToString } from "crypto-primitives-ts/lib/esm/conversions";
import { CreateVoteContext } from "./create-vote.types";
import { PrimesMappingTable } from "../../model/primes-mapping-table";
import { ExponentiationProof } from "crypto-primitives-ts/lib/esm/zeroknowledgeproofs/exponentiation_proof";
import { ImmutableBigInteger } from "crypto-primitives-ts/lib/esm/immutable_big_integer";
import { PlaintextEqualityProof } from "crypto-primitives-ts/lib/esm/zeroknowledgeproofs/plaintext_equality_proof";
import { ZeroKnowledgeProofService } from "crypto-primitives-ts/lib/esm/zeroknowledgeproofs/zero_knowledge_proof_service";
import { checkArgument, checkNotNull } from "crypto-primitives-ts/lib/esm/validation/preconditions";
import { ElGamalMultiRecipientMessage } from "crypto-primitives-ts/lib/esm/elgamal/elgamal_multi_recipient_message";
import { ElGamalMultiRecipientPublicKey } from "crypto-primitives-ts/lib/esm/elgamal/elgamal_multi_recipient_public_key";
import { ElGamalMultiRecipientCiphertext } from "crypto-primitives-ts/lib/esm/elgamal/elgamal_multi_recipient_ciphertext";
import { validateActualVotingOptions, validateUUID } from "../../services/validation-service";
import { MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS } from "../../voter-authentication/constants";

const phi: number = MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS;

/**
 * Implements the CreateVote algorithm described in the cryptographic protocol.
 *
 * @param {CreateVoteContext} context - the createVote context.
 * @param {string} verificationCardId - vc_id, the verification card id.
 * @param {GroupVector<PrimeGqElement>} selectedEncodedVotingOptions - p_id_hat, the voter's selected encoded voting options.
 * @param {string[]} selectedWriteIns - s_id_hat, the vector of selected write-ins.
 * @param {ElGamalMultiRecipientPublicKey} electionPublicKey - EL_pk, the election public key.
 * @param {ElGamalMultiRecipientPublicKey} choiceReturnCodesEncryptionPublicKey - pk_CCR, the choice return codes encryption public key.
 * @param {ZqElement} verificationCardSecretKey - k_id, the verification card secret key.
 * @returns {Vote} - the vote object.
 */
export function createVote(
  context: CreateVoteContext,
  verificationCardId: string,
  selectedEncodedVotingOptions: GroupVector<PrimeGqElement, GqGroup>,
  selectedWriteIns: string[],
  electionPublicKey: ElGamalMultiRecipientPublicKey,
  choiceReturnCodesEncryptionPublicKey: ElGamalMultiRecipientPublicKey,
  verificationCardSecretKey: ZqElement
): Vote {
  checkNotNull(context);
  const encryptionGroup: GqGroup = checkNotNull(context.encryptionGroup);
  const ee: string = validateUUID(context.electionEventId);
  const psi: number = context.numberOfSelectableVotingOptions;
  const p_tilde: GroupVector<PrimeGqElement, GqGroup> = checkNotNull(context.encodedVotingOptions);
  const v_tilde: string[] = checkNotNull(context.actualVotingOptions);
  validateActualVotingOptions(v_tilde);
  const sigma: string[] = checkNotNull(context.semanticInformation);
  const pTable: PrimesMappingTable = checkNotNull(context.primesMappingTable);
  const delta_hat: number = checkNotNull(context.numberOfAllowedWriteInsPlusOne);

  const vc_id: string = validateUUID(verificationCardId);
  const p_id_hat: GroupVector<PrimeGqElement, GqGroup> = checkNotNull(selectedEncodedVotingOptions);
  p_id_hat.elements
    .map(p_i_hat => p_i_hat.value.intValue())
    .forEach(p_i_hat_intValue => checkArgument(
      p_tilde.elements.map(p_i_tilde => p_i_tilde.value.intValue()).includes(p_i_hat_intValue),
      "The selected encoded voting options must be a subset of the encoded voting options."
    ));
  const s_id_hat = checkNotNull(selectedWriteIns);
  const EL_pk: ElGamalMultiRecipientPublicKey = checkNotNull(electionPublicKey);
  const pk_CCR: ElGamalMultiRecipientPublicKey = checkNotNull(choiceReturnCodesEncryptionPublicKey);
  const k_id: ZqElement = checkNotNull(verificationCardSecretKey);

  const randomService: RandomService = new RandomService();
  const zeroKnowledgeProofService: ZeroKnowledgeProofService = new ZeroKnowledgeProofService();
  const q: ImmutableBigInteger = encryptionGroup.q;
  const delta: number = EL_pk.size;

  // Cross-checks.
  checkArgument(p_tilde.size === v_tilde.length, "The encoded voting options and the actual voting options must have the same size.");
  checkArgument(p_id_hat.size === psi,
    "The size of the vector of selected encoded voting options must be equal to the number of selectable voting options");
  checkArgument(encryptionGroup.equals(p_id_hat.group),
    "The encryption group of the context must equal the encryption group of the selected encoded voting options.");
  checkArgument(encryptionGroup.equals(EL_pk.group),
    "The encryption group of the context must equal the encryption group of the election public key.");
  checkArgument(encryptionGroup.equals(pk_CCR.group),
    "The encryption group of the context must equal the encryption group of the choice return codes encryption public key.");
  checkArgument(encryptionGroup.hasSameOrderAs(k_id.group),
    "The encryption group of the context must equal the order of the verification card secret key.");

  // Requires.
  checkArgument(new Set(p_id_hat.elements.map(p_i_hat => p_i_hat.value.intValue())).size === p_id_hat.size,
    "The voter cannot select the same option twice.");
  checkArgument(0 < psi && psi <= phi,
    "The number of selectable voting options must be greater than zero and less than or equal to the maximum value of voting options.");
  checkArgument(0 < delta_hat && delta_hat <= delta,
    "The number of encoded write-ins must be smaller than or equal to the number of election public key elements.");

  // Operation.
  const w_id: GroupVector<GqElement, GqGroup> = EncodeWriteIns({ encryptionGroup: encryptionGroup }, s_id_hat, delta_hat);

  const identity: GqElement = encryptionGroup.identity;
  const reducer = (product: GqElement, currentValue: PrimeGqElement | GqElement) => product.multiply(currentValue);
  const rho: GqElement = p_id_hat.elements.reduce(reducer, identity);

  const r_value: ImmutableBigInteger = randomService.genRandomInteger(q);
  const r: ZqElement = ZqElement.create(r_value, ZqGroup.sameOrderAs(encryptionGroup));

  const E1: ElGamalMultiRecipientCiphertext = ElGamalMultiRecipientCiphertext.getCiphertext(new ElGamalMultiRecipientMessage([rho, ...w_id.elements]), r, EL_pk);

  const pCC_id_vector: GqElement[] = [];
  for (let i = 0; i < psi; i++) {
    pCC_id_vector[i] = p_id_hat.elements[i].exponentiate(k_id);
  }

  const pCC_id: ElGamalMultiRecipientMessage = new ElGamalMultiRecipientMessage(pCC_id_vector);

  const r_prime_value: ImmutableBigInteger = randomService.genRandomInteger(q);
  const r_prime: ZqElement = ZqElement.create(r_prime_value, ZqGroup.sameOrderAs(encryptionGroup));

  const E2: ElGamalMultiRecipientCiphertext = ElGamalMultiRecipientCiphertext.getCiphertext(pCC_id, r_prime, pk_CCR);

  const E1_tilde: ElGamalMultiRecipientCiphertext = ElGamalMultiRecipientCiphertext.create(E1.gamma, [E1.get(0)]).getCiphertextExponentiation(k_id);

  const E2_tilde_phis_product: GqElement = E2.phis.elements.reduce(reducer, identity);
  const E2_tilde: ElGamalMultiRecipientCiphertext = ElGamalMultiRecipientCiphertext.create(E2.gamma, [E2_tilde_phis_product]);

  const K_id: GqElement = encryptionGroup.generator.exponentiate(k_id);

  const EL_pk_toString: string[] = EL_pk.stream().map(EL_pk_i => integerToString(EL_pk_i.value));
  const phi_1_toString: string[] = E1.phis.elements.map(phi_1_i => integerToString(phi_1_i.value));
  const p_tilde_toString: string[] = p_tilde.elements.map(p_tilde_i => integerToString(p_tilde_i.value));
  const i_aux: string[] = ["CreateVote", ee, vc_id, ...EL_pk_toString,
    ...phi_1_toString,
    "EncodedVotingOptions", ...p_tilde_toString,
    "ActualVotingOptions", ...v_tilde,
    "SemanticInformation", ...sigma];

  const bases: GroupVector<GqElement, GqGroup> = GroupVector.of(encryptionGroup.generator, E1.gamma, E1.get(0));
  const gamma_1_k_id: GqElement = E1_tilde.gamma;
  const phi_1_0_k_id: GqElement = E1_tilde.get(0);
  const exponentiations: GroupVector<GqElement, GqGroup> = GroupVector.of(K_id, gamma_1_k_id, phi_1_0_k_id);
  const pi_Exp: ExponentiationProof = zeroKnowledgeProofService.genExponentiationProof(bases, k_id, exponentiations, i_aux);

  const pk_CCR_tilde: GqElement = pk_CCR.stream().slice(0, psi).reduce(reducer, identity);

  const randomness: GroupVector<ZqElement, ZqGroup> = GroupVector.of(r.multiply(k_id), r_prime);
  const pi_EqEnc: PlaintextEqualityProof = zeroKnowledgeProofService.genPlaintextEqualityProof(E1_tilde, E2_tilde, EL_pk.get(0), pk_CCR_tilde, randomness, i_aux);

  return {
    encryptedVote: E1,
    encryptedPartialChoiceReturnCodes: E2,
    exponentiatedEncryptedVote: E1_tilde,
    exponentiationProof: pi_Exp,
    plaintextEqualityProof: pi_EqEnc
  };
}
