/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import type {PrimesMappingTableEntry} from "../../model/primes-mapping-table-entry";
import type {PrimesMappingTable} from "../../model/primes-mapping-table";
import {GroupVector} from "crypto-primitives-ts/lib/cjs/group_vector";
import {GqGroup} from "crypto-primitives-ts/lib/cjs/math/gq_group";
import {checkArgument, checkNotNull} from "crypto-primitives-ts/lib/cjs/validation/preconditions";
import {PrimeGqElement} from "crypto-primitives-ts/lib/cjs/math/prime_gq_element";
import {validateActualVotingOptions} from "../../services/validation-service";

module.exports = (function () {
	"use strict";

	/**
	 * Implements the GetEncodedVotingOptions phase of the protocol.
	 *
	 * @param {PrimesMappingTable} primesMappingTable, pTable, the primes mapping table of size n. Must be non-null. {@link PrimesMappingTableEntry}
	 * constructor validate the actual voting option.
	 * @param {string[]} actualVotingOptions, the actual voting options. Must be non-null and a subset of the pTable's actual voting options.
	 * All actual voting options must be valid xs:token.
	 * @returns {GroupVector<PrimeGqElement, GqGroup>}, the list of encoded voting options.
	 */
	function getEncodedVotingOptions(primesMappingTable: PrimesMappingTable, actualVotingOptions: string[]) {
		checkNotNull(primesMappingTable);
		checkNotNull(actualVotingOptions);

		// Input
		const pTable: GroupVector<PrimesMappingTableEntry, GqGroup> = primesMappingTable.getPTable();
		const v_vector: string[] = [...actualVotingOptions];
		v_vector.forEach(vector => validateActualVotingOptions(vector));

		const m_prime: number = v_vector.length;
		const n: number = primesMappingTable.size();

		// Require
		checkArgument(m_prime <= n, "The size of the actual voting options must be smaller or equal to the size of the primes mapping table. [m_prime: %s, n: %s]", m_prime, n);
		// By construction, the pTable guarantees that m_prime > 0
		const pTable_v_vector: string[] = pTable.elements.map(entry => entry.actualVotingOption());

		checkActualVotingOptionsInPTable(v_vector, pTable_v_vector);

		checkArgument(actualVotingOptionsInPTable.length === v_vector.length, "The actual voting options must be a subset of the primes mapping table's actual voting options.");

		// Operation
		if (m_prime === 0) {
			// m <- n
			return GroupVector.from(pTable.elements.map(entry => entry.encodedVotingOption()));
		} else {
			// m <- m'
			return GroupVector.from(pTable.elements.filter(pTableEntry => v_vector.includes(pTableEntry.actualVotingOption()))
				.map(pTableEntry => pTableEntry.encodedVotingOption()));
		}
	}

	/**
	 * Implements the require statement v_vector ⊆ pTable.
	 *
	 * @param {string[]} v_vector, used for pTable_v_vector.
	 *
	 * @param {string[]} pTable_v_vector, the actual voting options. Must be non-null and a subset of the pTable's actual voting options.
	 *
	 * @returns {boolean}, true if the element is present in the list.
	 */
	function checkActualVotingOptionsInPTable(v_vector: string[], pTable_v_vector: string[]){
		// We remove each element to treat duplicate actual voting options. The method remove will return true if the element is present in the list.
		const actualVotingOptionsInPTable: string[] = v_vector.filter(option => {
			const index = pTable_v_vector.indexOf(option);
			if (index !== -1) {
				pTable_v_vector.splice(index, 1);
				return true;
			}
			return false;
		});
	}

	return {
		getEncodedVotingOptions: getEncodedVotingOptions
	};

})();
