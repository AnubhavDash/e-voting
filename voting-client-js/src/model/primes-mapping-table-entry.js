/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import {GqGroup} from "crypto-primitives-ts/lib/cjs/math/gq_group";
import {PrimeGqElement} from "crypto-primitives-ts/lib/cjs/math/prime_gq_element";
import {checkNotNull} from "crypto-primitives-ts/lib/cjs/validation/preconditions";
import {GroupVectorElement} from "crypto-primitives-ts/lib/cjs/group_vector_element";
import {validateActualVotingOptions, validateNonBlankUCS} from "../services/validation-service";

/**
 * Represents an entry, say the i-th entry, of the primes mapping table - pTable.
 */
export class PrimesMappingTableEntry implements GroupVectorElement<GqGroup> {

	private actualVotingOption: string;
	private encodedVotingOption: PrimeGqElement;
	private semanticInformation: string;

	constructor(actualVotingOption: string, encodedVotingOption: PrimeGqElement, semanticInformation: string) {
		this.actualVotingOption = actualVotingOption;
		validateActualVotingOptions(this.actualVotingOption);
		this.encodedVotingOption = encodedVotingOption
		checkNotNull(this.encodedVotingOption);
		this.semanticInformation = semanticInformation
		validateNonBlankUCS(this.semanticInformation);
	}

	public getGroup(): GqGroup {
		return this.encodedVotingOption.group;
	}

}
