/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.preliminaries.extractedelectionevent;

import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_SUPPORTED_NUMBER_OF_SELECTIONS;
import static ch.post.it.evoting.evotinglibraries.domain.VotingOptionsConstants.MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableBigInteger;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;

/**
 * Represents an extracted verification card set.
 *
 * @param verificationCardSetId            vcs, the verification card set id. Must be non-null and a valid UUID.
 * @param hashContext                      h, the hash context. Must be non-null.
 * @param numberOfSelections               &psi;, the number of selections. Must be in range [1, &psi;<sub>sup</sub>].
 * @param numberOfWriteInsPlusOne          &delta;, the number of write-ins + 1. Must be in range [1, &delta;<sub>sup</sub>].
 * @param longVoteCastReturnCodesAllowList L_lVCC, the long Vote Cast Return Codes allow list. Must be non-null and not empty.
 */
public record ExtractedVerificationCardSet(String verificationCardSetId,
										   String hashContext,
										   int numberOfSelections,
										   int numberOfWriteInsPlusOne,
										   ImmutableList<String> longVoteCastReturnCodesAllowList) implements HashableList {

	public ExtractedVerificationCardSet {
		validateUUID(verificationCardSetId);
		checkNotNull(hashContext);
		checkNotNull(longVoteCastReturnCodesAllowList);

		checkArgument(numberOfSelections > 0, "The number of selections must be strictly positive. [psi: %s]", numberOfSelections);
		checkArgument(numberOfSelections <= MAXIMUM_SUPPORTED_NUMBER_OF_SELECTIONS,
				"The number of selections must be smaller or equal to the maximum supported number of selections. [psi: %s, psi_sup: %s]",
				numberOfSelections, MAXIMUM_SUPPORTED_NUMBER_OF_SELECTIONS);

		checkArgument(numberOfWriteInsPlusOne > 0, "The number of write-ins + 1 must be strictly positive. [delta: %s]", numberOfWriteInsPlusOne);
		checkArgument(numberOfWriteInsPlusOne <= MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS + 1,
				"The number of write-ins + 1 must be smaller or equal to the maximum supported number of write-ins + 1. [delta: %s, delta_sup: %s]",
				numberOfWriteInsPlusOne, MAXIMUM_SUPPORTED_NUMBER_OF_WRITE_INS + 1);

		checkArgument(!longVoteCastReturnCodesAllowList.isEmpty(), "The long Vote Cast Return Codes allow list must not be empty.");
	}

	@Override
	public ImmutableList<? extends Hashable> toHashableForm() {
		return ImmutableList.of(
				HashableString.from(verificationCardSetId),
				HashableString.from(hashContext),
				HashableBigInteger.from(numberOfSelections),
				HashableBigInteger.from(numberOfWriteInsPlusOne),
				longVoteCastReturnCodesAllowList.stream()
						.map(HashableString::from)
						.collect(HashableList.toHashableList()));
	}

}
