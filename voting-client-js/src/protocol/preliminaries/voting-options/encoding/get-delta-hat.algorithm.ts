/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import {GqGroup} from "crypto-primitives-ts/lib/esm/math/gq_group";
import {GroupVector} from "crypto-primitives-ts/lib/esm/group_vector";
import {PrimesMappingTable} from "../../../../model/primes-mapping-table";
import {checkNotNull} from "crypto-primitives-ts/lib/esm/validation/preconditions";
import {getWriteInEncodedVotingOptions} from "./get-write-in-encoded-voting-options.algorithm";
import {PrimeGqElement} from "crypto-primitives-ts/lib/esm/math/prime_gq_element";

/**
 * Implements the GetDeltaHat algorithm.
 *
 * @param {PrimesMappingTable} primesMappingTable - pTable, the primes mapping table of size n. Must be non-null.
 *
 * @returns {number} -  the number of allowed write-ins + 1.
 */
export function getDeltaHat(primesMappingTable: PrimesMappingTable): number {
	checkNotNull(primesMappingTable);

	// Operation
	const p_tilde_vector: GroupVector<PrimeGqElement, GqGroup> = getWriteInEncodedVotingOptions(primesMappingTable)

	return p_tilde_vector.size + 1;
}

