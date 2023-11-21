/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import {GqGroup} from "crypto-primitives-ts/lib/esm/math/gq_group";
import {GroupVector} from "crypto-primitives-ts/lib/esm/group_vector";
import {PrimesMappingTable} from "../../../../model/primes-mapping-table";
import {PrimesMappingTableEntry} from "../../../../model/primes-mapping-table-entry";
import {checkNotNull} from "crypto-primitives-ts/lib/esm/validation/preconditions";
import {VotingOptionType} from "./voting-option.type";
import {PrimeGqElement} from "crypto-primitives-ts/lib/esm/math/prime_gq_element";

/**
 * Implements the GetWriteInEncodedVotingOptions algorithm.
 *
 * @param {PrimesMappingTable} primesMappingTable - pTable, the primes mapping table of size n. Must be non-null.
 *
 * @returns {GroupVector<PrimeGqElement, GqGroup>} -  the list of encoded voting options that correspond to write-in voting options.
 */
export function getWriteInEncodedVotingOptions(primesMappingTable: PrimesMappingTable): GroupVector<PrimeGqElement, GqGroup> {
	checkNotNull(primesMappingTable);

	// Input
	const pTable: GroupVector<PrimesMappingTableEntry, GqGroup> = primesMappingTable.pTable;

	// Operation
	return GroupVector.from(pTable.elements
		.filter(entry => entry.semanticInformation.startsWith(VotingOptionType.WRITE_IN))
		.map(entry => entry.encodedVotingOption));
}

