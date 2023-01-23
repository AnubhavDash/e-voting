/*
 * (c) Copyright 2023 Swiss Post Ltd
 */
package ch.post.it.evoting.domain.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateBase32NoPadAlphabet;
import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;

public record VoterInitialCodes(String voterIdentification,
								String votingCardId,
								String verificationCardId,
								String startVotingKey,
								String extendedAuthenticationFactor,
								String ballotCastingKey) implements HashableList {

	private static final int SVK_LENGTH = 24;
	private static final int BCK_LENGTH = 9;

	public VoterInitialCodes {
		checkNotNull(voterIdentification);
		validateUUID(votingCardId);
		validateUUID(verificationCardId);
		checkNotNull(extendedAuthenticationFactor);
		checkNotNull(ballotCastingKey);

		checkArgument(!voterIdentification.isEmpty() && !voterIdentification.isBlank());
		checkArgument(extendedAuthenticationFactor.matches("\\d{8}"), "The extended authentication factor should be a string of 8 decimal numbers.");

		final int l_SVK = SVK_LENGTH;
		validateBase32NoPadAlphabet(startVotingKey, l_SVK);

		final int l_BCK = BCK_LENGTH;
		checkArgument(ballotCastingKey.matches(String.format("\\d{%s}", l_BCK)),
				"The ballot casting key should be a string of l_BCK decimal numbers. [l_BCK: %s]", l_BCK);
	}

	@Override
	public List<Hashable> toHashableForm() {
		return List.of(
				HashableString.from(voterIdentification()),
				HashableString.from(votingCardId()),
				HashableString.from(verificationCardId()),
				HashableString.from(startVotingKey()),
				HashableString.from(extendedAuthenticationFactor()),
				HashableString.from(ballotCastingKey())
		);
	}
}

