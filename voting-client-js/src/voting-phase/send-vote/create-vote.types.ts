/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { GqGroup } from "crypto-primitives-ts/lib/esm/math/gq_group";
import { GroupVector } from "crypto-primitives-ts/lib/esm/group_vector";
import { PrimeGqElement } from "crypto-primitives-ts/lib/esm/math/prime_gq_element";
import { PrimesMappingTable } from "../../model/primes-mapping-table";

/**
 * @property {GqGroup} encryptionGroup - the encryption parameters p - q and g.
 * @property {string} electionEventId - ee, the election event id.
 * @property {number} numberOfSelectableVotingOptions - psi, the number of selectable voting options.
 * @property {GroupVector<PrimeGqElement>} encodedVotingOptions - p_tilde, the encoded voting options.
 * @property {string[]} actualVotingOptions - v_tilde, the actual voting options.
 * @property {string[]} semanticInformation - sigma, the semanticInformation.
 */
export interface CreateVoteContext {
  encryptionGroup: GqGroup;
  electionEventId: string;
  numberOfSelectableVotingOptions: number;
  encodedVotingOptions: GroupVector<PrimeGqElement, GqGroup>;
  actualVotingOptions: string[];
  semanticInformation: string [];
  primesMappingTable: PrimesMappingTable;
  numberOfAllowedWriteInsPlusOne: number;
}