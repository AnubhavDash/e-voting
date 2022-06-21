/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.mixoffline;

import static ch.post.it.evoting.cryptoprimitives.domain.VotingOptionsConstants.MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS;
import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;

/**
 * Represents the context of the verification of the voting client proofs.
 */
public class VerifyVotingClientProofsContext {

	private final String electionEventId;
	private final int numberOfSelectableVotingOptions;
	private final int numberOfAllowedWriteInsPlusOne;

	private VerifyVotingClientProofsContext(final String electionEventId, final int numberOfSelectableVotingOptions,
			final int numberOfAllowedWriteInsPlusOne) {
		validateUUID(electionEventId);

		final int psi = numberOfSelectableVotingOptions;
		final int delta_hat = numberOfAllowedWriteInsPlusOne;

		checkArgument(psi >= 1, "The number of selectable voting options should be greater or equal to one. [psi: %s]", psi);
		checkArgument(psi <= MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS,
				"The number of selectable voting options should be smaller or equal to %s. [psi: %s]",
				MAXIMUM_NUMBER_OF_SELECTABLE_VOTING_OPTIONS, psi);
		checkArgument(0 < delta_hat, "The number of allowed write ins plus one must be a strictly positive number. [delta_hat: %s]", delta_hat);

		this.electionEventId = electionEventId;
		this.numberOfSelectableVotingOptions = numberOfSelectableVotingOptions;
		this.numberOfAllowedWriteInsPlusOne = numberOfAllowedWriteInsPlusOne;
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public int getNumberOfSelectableVotingOptions() {
		return numberOfSelectableVotingOptions;
	}

	public int getNumberOfAllowedWriteInsPlusOne() {
		return numberOfAllowedWriteInsPlusOne;
	}

	public static class Builder {

		private String electionEventId;
		private int numberOfSelectableVotingOptions;
		private int numberOfAllowedWriteInsPlusOne;

		public VerifyVotingClientProofsContext build() {
			return new VerifyVotingClientProofsContext(electionEventId, numberOfSelectableVotingOptions, numberOfAllowedWriteInsPlusOne);
		}

		public VerifyVotingClientProofsContext.Builder electionEventId(final String electionEventId) {
			this.electionEventId = electionEventId;
			return this;
		}

		public VerifyVotingClientProofsContext.Builder numberOfSelectableVotingOptions(final int numberOfSelectableVotingOptions) {
			this.numberOfSelectableVotingOptions = numberOfSelectableVotingOptions;
			return this;
		}

		public VerifyVotingClientProofsContext.Builder numberOfAllowedWriteInsPlusOne(final int numberOfAllowedWriteInsPlusOne) {
			this.numberOfAllowedWriteInsPlusOne = numberOfAllowedWriteInsPlusOne;
			return this;
		}
	}

}
