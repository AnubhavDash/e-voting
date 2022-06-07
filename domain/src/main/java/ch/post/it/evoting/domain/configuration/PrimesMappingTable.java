/*
 * (c) Copyright 2022. Swiss Post Ltd
 */
package ch.post.it.evoting.domain.configuration;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;

/**
 * Represents the primes mapping table - pTable = ((v<sub>0</sub>, p&#771;<sub>0</sub>),...,(v<sub>n-1</sub>, p&#771;<sub>n-1</sub>)) - an ordered
 * list of {@link PrimesMappingTableEntry} elements with
 * <ul>
 *     <li>Encoded voting options p&#771; = (p&#771;<sub>0</sub>,...,p&#771;<sub>n-1</sub>)</li>
 *     <li>Actual voting options v&#771; = (v<sub>0</sub>,...,v<sub>n-1</sub>)</li>
 * </ul>
 */
public class PrimesMappingTable {

	private final List<PrimesMappingTableEntry> pTable = new ArrayList<>();

	/**
	 * Adds the given primes mapping table entry to the primes mapping table.
	 *
	 * @param primesMappingTableEntry the primes mapping table entry to be added. Must be non-null and its encoded voting option must not be part of
	 *                                the existing primes mapping table.
	 * @return {@code true} (as specified by {@link Collection#add})
	 * @throws NullPointerException     if the primes mapping table entry is null.
	 * @throws IllegalArgumentException if the encoded voting option of the primes mapping table entry is already contained in the primes mapping
	 *                                  table.
	 */
	public boolean add(final PrimesMappingTableEntry primesMappingTableEntry) {
		checkNotNull(primesMappingTableEntry);

		final Set<GqElement> existingEncodedVotingOptions = pTable.stream()
				.map(PrimesMappingTableEntry::encodedVotingOption)
				.collect(Collectors.toSet());
		final GqElement encodedVotingOption = primesMappingTableEntry.encodedVotingOption();
		checkArgument(existingEncodedVotingOptions.add(encodedVotingOption),
				"Encoded voting option already exists in the primes mapping table. [encoded voting option: %s]", encodedVotingOption);

		return pTable.add(primesMappingTableEntry);
	}

	/**
	 * Returns the number of elements in this primes mapping table.  If this primes mapping table contains more than {@code Integer.MAX_VALUE}
	 * elements, returns {@code Integer.MAX_VALUE}.
	 *
	 * @return the number of elements in this primes mapping table.
	 */
	public int size() {
		return pTable.size();
	}

	public List<PrimesMappingTableEntry> getPTable() {
		return List.copyOf(pTable);
	}

	/**
	 * Returns a copy of the given primes mapping table containing the elements of the table, in its iteration order. If the given primes mapping
	 * table is subsequently modified, the returned primes mapping table will not reflect such modifications.
	 *
	 * @param primesMappingTable the primes mapping table to copy. Must be non-null.
	 * @return a copy of the given primes mapping table.
	 * @throws NullPointerException if the given primes mapping table is null.
	 */
	public static PrimesMappingTable copyOf(final PrimesMappingTable primesMappingTable) {
		checkNotNull(primesMappingTable);

		final PrimesMappingTable copyOfPrimesMappingTable = new PrimesMappingTable();
		primesMappingTable.getPTable().forEach(copyOfPrimesMappingTable::add);

		return copyOfPrimesMappingTable;
	}
}
