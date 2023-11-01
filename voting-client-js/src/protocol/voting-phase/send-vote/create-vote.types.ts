/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { GqGroup } from "crypto-primitives-ts/lib/esm/math/gq_group";
import { PrimesMappingTable } from "../../../model/primes-mapping-table";

/**
 * @property {GqGroup} encryptionGroup - the encryption parameters p - q and g.
 * @property {string} electionEventId - ee, the election event id.
 * @property {string} verificationCardSetId - vcs, the verification card set id.
 * @property {PrimesMappingTable} primesMappingTable - pTable, the primes mapping table.
 * @property {number} numberOfAllowedWriteInsPlusOne - delta_hat, the number of allowed write-ins + 1
 */
export interface CreateVoteContext {
  encryptionGroup: GqGroup;
  electionEventId: string;
  verificationCardSetId: string;
  primesMappingTable: PrimesMappingTable;
  numberOfAllowedWriteInsPlusOne: number;
}
