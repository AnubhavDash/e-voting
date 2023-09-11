/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { GqGroup } from "crypto-primitives-ts/lib/esm/math/gq_group";
import { GroupVector } from "crypto-primitives-ts/lib/esm/group_vector";
import { PrimesMappingTable } from "../../model/primes-mapping-table";
import { PrimesMappingTableEntry } from "../../model/primes-mapping-table-entry";
import { validateActualVotingOption } from "../../services/validation-service";
import { checkArgument, checkNotNull } from "crypto-primitives-ts/lib/esm/validation/preconditions";

/**
 * Implements the GetEncodedVotingOptions phase of the protocol.
 *
 * @param {PrimesMappingTable} primesMappingTable - pTable, the primes mapping table of size n. Must be non-null. {@link PrimesMappingTableEntry}
 * constructor validate the actual voting option.
 * @param {string[]} actualVotingOptions - the list of actual voting options. Must be non-null and a subset of the pTable's actual voting options.
 * All actual voting options must be valid xs:token.
 *
 * @returns {GroupVector<PrimeGqElement, GqGroup>} - the list of encoded voting options.
 */
export function getEncodedVotingOptions(primesMappingTable: PrimesMappingTable, actualVotingOptions: string[]) {
  checkNotNull(primesMappingTable);
  checkNotNull(actualVotingOptions);

  // Input
  const pTable: GroupVector<PrimesMappingTableEntry, GqGroup> = primesMappingTable.pTable;
  const v_vector: string[] = [...actualVotingOptions];
  v_vector.forEach(vector => validateActualVotingOption(vector));

  const m_prime: number = v_vector.length;
  const n: number = primesMappingTable.size();

  // Require
  checkArgument(m_prime <= n, `The size of the actual voting options must be smaller or equal to the size of the primes mapping table. [m_prime: ${m_prime}, n: ${n}]`);
  // By construction, the pTable guarantees that m_prime > 0
  const pTable_v_vector: string[] = pTable.elements.map(entry => entry.actualVotingOption);

  checkActualVotingOptionsInPTable(v_vector, pTable_v_vector);

  // Operation
  if (m_prime === 0) {
    // m <- n
    return GroupVector.from(pTable.elements.map(entry => entry.encodedVotingOption));
  } else {
    // m <- m'
    return GroupVector.from(pTable.elements.filter(pTableEntry => v_vector.includes(pTableEntry.actualVotingOption))
      .map(pTableEntry => pTableEntry.encodedVotingOption));
  }
}

/**
 * Implements the require statement v_vector ⊆ pTable.
 *
 * @param {string[]} v_vector - used for pTable_v_vector.
 * @param {string[]} pTable_v_vector - the actual voting options. Must be non-null and a subset of the pTable's actual voting options.
 *
 * @returns {boolean} - true if the element is present in the list.
 */
function checkActualVotingOptionsInPTable(v_vector: string[], pTable_v_vector: string[]) {
  // We remove each element to treat duplicate actual voting options. The method remove will return true if the element is present in the list.
  const actualVotingOptionsInPTable: string[] = v_vector.filter(option => {
    const index: number = pTable_v_vector.indexOf(option);
    if (index !== -1) {
      pTable_v_vector.splice(index, 1);
      return true;
    }
    return false;
  });

  checkArgument(actualVotingOptionsInPTable.length === v_vector.length, "The actual voting options must be a subset of the primes mapping table's actual voting options.");
}

