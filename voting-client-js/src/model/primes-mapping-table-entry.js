/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import {GqGroup} from "crypto-primitives-ts/lib/cjs/math/gq_group";
import {PrimeGqElement} from "crypto-primitives-ts/lib/cjs/math/prime_gq_element";
import {checkNotNull} from "crypto-primitives-ts/lib/cjs/validation/preconditions";
import {GroupVectorElement} from "crypto-primitives-ts/lib/cjs/group_vector_element";
import {validateActualVotingOptions, validateNonBlankUCS, validateXsToken} from "../services/validation-service";

/**
 * Represents an entry, say the i-th entry, of the primes mapping table - pTable.
 */
export class PrimesMappingTableEntry implements GroupVectorElement<GqGroup> {

	private actualVotingOption: string;
	private encodedVotingOption: PrimeGqElement;
	private semanticInformation: string;
	private correctnessInformation: string;

	/**
	 *
	 * @param actualVotingOption     v<sub>i</sub>, the actual voting option. Must be non-null. It must not be blank and its length must be at most
	 *                               {@value ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants#MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH}.
	 * @param encodedVotingOption    p&#771;<sub>i</sub>, the encoded voting option. Must be non-null.
	 * @param semanticInformation    &#963;<sub>i</sub>, the semantic information related to the voting option. Must be non-null. It must not be blank.
	 * @param correctnessInformation &#964;<sub>i</sub>, the correctness information related to the voting option. Must be non-null and a valid xml
	 *                               xs:token.
	 */
	constructor(actualVotingOption: string, encodedVotingOption: PrimeGqElement, semanticInformation: string, correctnessInformation: string) {
		this.actualVotingOption = actualVotingOption;
		validateActualVotingOptions(this.actualVotingOption);
		this.encodedVotingOption = encodedVotingOption
		checkNotNull(this.encodedVotingOption);
		this.semanticInformation = semanticInformation
		validateNonBlankUCS(this.semanticInformation);
		this.correctnessInformation = correctnessInformation;
		validateXsToken(this.correctnessInformation);
	}

	public getGroup(): GqGroup {
		return this.encodedVotingOption.group;
	}

}
