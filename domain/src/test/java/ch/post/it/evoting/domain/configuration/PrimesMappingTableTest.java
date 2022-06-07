/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.configuration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.test.tools.TestGroupSetup;

@DisplayName("A PrimesMappingTable")
class PrimesMappingTableTest extends TestGroupSetup {

	private static final String actualVotingOption = "actualVotingOption";
	private static final GqElement encodedVotingOption = gqGroupGenerator.genMember();
	private static final PrimesMappingTableEntry primesMappingTableEntry = new PrimesMappingTableEntry(actualVotingOption, encodedVotingOption);

	private PrimesMappingTable primesMappingTable;

	@BeforeEach
	void setUpEach() {
		primesMappingTable = new PrimesMappingTable();
	}

	@Test
	@DisplayName("adding a null entry, throws a NullPointerException.")
	void addNullEntryThrows() {
		assertThrows(NullPointerException.class, () -> primesMappingTable.add(null));
	}

	@Test
	@DisplayName("adding a non-null entry behaves as expected.")
	void addBehavesAsExpected() {
		assertEquals(0, primesMappingTable.size());
		assertTrue(primesMappingTable.add(primesMappingTableEntry));
		assertEquals(1, primesMappingTable.size());
	}

	@Test
	@DisplayName("adding an entry whose encoded voting option already exists, throws an IllegalArgumentException.")
	void addAlreadyExistingEncodedVotingOptionEntryThrows() {
		primesMappingTable.add(primesMappingTableEntry);

		IllegalArgumentException illegalArgumentException =
				assertThrows(IllegalArgumentException.class, () -> primesMappingTable.add(primesMappingTableEntry));

		assertEquals(
				String.format("Encoded voting option already exists in the primes mapping table. [encoded voting option: %s]", encodedVotingOption),
				Throwables.getRootCause(illegalArgumentException).getMessage());

		final PrimesMappingTableEntry otherPrimesMappingTableEntry = new PrimesMappingTableEntry("otherActualVotingOption", encodedVotingOption);
		illegalArgumentException = assertThrows(IllegalArgumentException.class, () -> primesMappingTable.add(otherPrimesMappingTableEntry));

		assertEquals(
				String.format("Encoded voting option already exists in the primes mapping table. [encoded voting option: %s]", encodedVotingOption),
				Throwables.getRootCause(illegalArgumentException).getMessage());
	}

	@Test
	@DisplayName("calling copyOf with a null input, throws a NullPointerException.")
	void nullCopyOf() {
		assertThrows(NullPointerException.class, () -> PrimesMappingTable.copyOf(null));
	}

	@Test
	@DisplayName("calling copyOf with a null input, throws a NullPointerException.")
	void copyOfBehavesAsExpected() {
		final GqElement otherEncodedVotingOption = gqGroupGenerator.otherElement(encodedVotingOption);
		primesMappingTable.add(primesMappingTableEntry);
		primesMappingTable.add(new PrimesMappingTableEntry("otherActualVotingOption", otherEncodedVotingOption));

		final PrimesMappingTable copyOfPrimesMappingTable = assertDoesNotThrow(() -> PrimesMappingTable.copyOf(primesMappingTable));
		assertEquals(2, copyOfPrimesMappingTable.size());

		GqElement otherEncodedVotingOption2;
		do {
			otherEncodedVotingOption2 = gqGroupGenerator.otherElement(otherEncodedVotingOption);
		} while (otherEncodedVotingOption2.equals(encodedVotingOption));
		primesMappingTable.add(new PrimesMappingTableEntry("otherActualVotingOption2", otherEncodedVotingOption2));

		assertEquals(3, primesMappingTable.size());
		assertEquals(2, copyOfPrimesMappingTable.size());
	}
}
