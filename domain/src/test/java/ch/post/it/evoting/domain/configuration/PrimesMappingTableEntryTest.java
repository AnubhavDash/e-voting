/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.configuration;

import static ch.post.it.evoting.cryptoprimitives.domain.VotingOptionsConstants.MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.common.base.Throwables;

import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.test.tools.TestGroupSetup;

@DisplayName("A PrimesMappingTableEntry")
class PrimesMappingTableEntryTest extends TestGroupSetup {

	private static final String actualVotingOption = "b9c57a40-a555-35e1-972c-a1a6b7e03381";
	private static PrimeGqElement encodedVotingOption;

	@BeforeAll
	static void setUpAll() {
		encodedVotingOption = gqGroupGenerator.genSmallPrimeMember();
	}

	@Test
	@DisplayName("created with a null actual voting option, throws a NullPointerException.")
	void nullActualVotingOption() {
		assertThrows(NullPointerException.class, () -> new PrimesMappingTableEntry(null, encodedVotingOption));
	}

	@Test
	@DisplayName("created with a null encoded voting option, throws a NullPointerException.")
	void nullEncodedVotingOption() {
		assertThrows(NullPointerException.class, () -> new PrimesMappingTableEntry(actualVotingOption, null));
	}

	@Test
	@DisplayName("created with an empty actual voting option, throws an IllegalArgumentException.")
	void emptyActualVotingOption() {
		final IllegalArgumentException illegalArgumentException = assertThrows(IllegalArgumentException.class,
				() -> new PrimesMappingTableEntry("", encodedVotingOption));

		assertEquals("The actual voting option cannot be blank.", Throwables.getRootCause(illegalArgumentException).getMessage());
	}

	@Test
	@DisplayName("created with a blank actual voting option, throws an IllegalArgumentException.")
	void blankActualVotingOption() {
		final IllegalArgumentException illegalArgumentException = assertThrows(IllegalArgumentException.class,
				() -> new PrimesMappingTableEntry(" ", encodedVotingOption));

		assertEquals("The actual voting option cannot be blank.", Throwables.getRootCause(illegalArgumentException).getMessage());
	}

	@Test
	@DisplayName("created with an actual voting option too large, throws an IllegalArgumentException.")
	void largeActualVotingOption() {
		final String largeActualVotingOption = "8KU8zJ0OR0ZDgLTDopHrVRAg4c55w8gqdjHPYWx6kh8CIkRQNbF";

		final IllegalArgumentException illegalArgumentException = assertThrows(IllegalArgumentException.class,
				() -> new PrimesMappingTableEntry(largeActualVotingOption, encodedVotingOption));

		assertEquals(String.format("The actual voting option length must not exceed %s. [length: %s]",
						MAXIMUM_ACTUAL_VOTING_OPTION_LENGTH, largeActualVotingOption.length()),
				Throwables.getRootCause(illegalArgumentException).getMessage());
	}

	@Test
	@DisplayName("created with a non-null values does not throw.")
	void withNonNullValuesDoesNotThrow() {
		assertDoesNotThrow(() -> new PrimesMappingTableEntry(actualVotingOption, encodedVotingOption));
	}
}
