/*
 * (c) Copyright 2022. Swiss Post Ltd
 */
package ch.post.it.evoting.domain.configuration;

import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;

/**
 * Represents an entry, say the i-th entry, of the primes mapping table - pTable.
 *
 * @param actualVotingOption  v<sub>i</sub>, the actual voting option. Must be non-null.
 * @param encodedVotingOption p&#771;<sub>i</sub>, the encoded voting option. Must be non-null.
 */
public record PrimesMappingTableEntry(String actualVotingOption,
									  GqElement encodedVotingOption) {

	public PrimesMappingTableEntry {
		checkNotNull(actualVotingOption);
		checkNotNull(encodedVotingOption);
	}
}
