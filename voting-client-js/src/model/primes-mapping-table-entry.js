/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import {GqGroup} from "crypto-primitives-ts/lib/cjs/math/gq_group";
import {PrimeGqElement} from "crypto-primitives-ts/lib/cjs/math/prime_gq_element";
import {checkArgument, checkNotNull} from "crypto-primitives-ts/lib/cjs/validation/preconditions";


/**
 * Represents an entry, say the i-th entry, of the primes mapping table - pTable.
 */
export class PrimesMappingTableEntry {

	private actualVotingOption: String;
	private encodedVotingOption: PrimeGqElement;
	private semanticInformation: String;

	private ALIAS_JOIN_DELIMITER = "|";
	private ALIAS_SPLIT_REGEX = "\\" + this.ALIAS_JOIN_DELIMITER;
	private MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH = 50;

	constructor(actualVotingOption: string, encodedVotingOption: PrimeGqElement, semanticInformation: string) {
		this.validateActualVotingOption(this.actualVotingOption = actualVotingOption);
		checkNotNull(this.encodedVotingOption = encodedVotingOption);
		this.validateNonBlankUCS(this.semanticInformation = semanticInformation);
	}

	private validateActualVotingOption(actualVotingOption: string): void {
		checkNotNull(actualVotingOption);

		const identifications: string[] = actualVotingOption.split(this.ALIAS_SPLIT_REGEX);
		checkArgument(
			identifications.length === 1 || identifications.length === 2,
			"The actual voting option should be either one identification or two identifications concatenated using %s.",
			this.ALIAS_JOIN_DELIMITER
		);

		identifications.forEach(this.validateXsToken());
	}

	/**
	 * Validates that the input string is a valid non blank UTF8 string.
	 *
	 * @param toValidate the string to validate. Must be non-null.
	 * @return the validated input string.
	 * @throws NullPointerException      if the string is null.
	 * @throws IllegalArgumentException  if the string is blank.
	 * @throws FailedValidationException if the string validation fails.
	 */
	private validateNonBlankUCS(toValidate: string): void {
		checkNotNull(toValidate);
		checkArgument(!toValidate.trim().length === 0, "String to validate must not be blank.");

		const encoder = new TextEncoder();

		try {
			// Check that s is a valid UTF-8 string
			const buffer = encoder.encode(toValidate);
			const result = new Uint8Array(buffer);

			return toValidate;
		} catch (e) {
			throw new Error("The string does not correspond to a valid sequence of UTF-8 encoding.");
		}
	}

	/**
	 * Validates that the input string is a xml xs:token of at most {@value VotingOptionsConstants#MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH} characters.
	 *
	 * @param toValidate the string to validate. Must be non-null.
	 * @throws NullPointerException      if the string is null.
	 * @throws FailedValidationException if the string validation fails.
	 */
	private validateXsToken(toValidate: string): string {
		checkNotNull(toValidate);
		const validXmlTokenPattern = new RegExp(`^[\\w\\-]{1,${this.MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH}}$`);
		return this.validateInAlphabet(toValidate, validXmlTokenPattern);
	}

	private validateInAlphabet(toValidate: string, pattern: RegExp): string {
		checkNotNull(toValidate);
		checkNotNull(pattern);

		if (!pattern.test(toValidate)) {
			throw new Error(
				`The given string does not comply with the required format. [string: ${toValidate}, format: ${pattern.source}].`
			);
		}

		return toValidate;
	}

	public getGroup(): GqGroup {
		return this.encodedVotingOption.group;
	}

}