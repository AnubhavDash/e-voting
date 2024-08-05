/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.process.voting.authenticatevoter;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import ch.post.it.evoting.evotinglibraries.domain.electoralmodel.ElectionTexts;
import ch.post.it.evoting.evotinglibraries.domain.electoralmodel.VoteTexts;

/**
 * Holds the information needed by the voting client during authentication. The presence of fields depends on if it is (and when) a re-login.
 * <p>
 * <ul>
 *     <li>first authentication: only {@code votesTexts} and/or {@code electionsTexts} are present.</li>
 *     <li>authentication after vote has been sent, before confirmed: {@code votesTexts}, {@code electionsTexts} and {@code shortChoiceReturnCodes} are present.</li>
 *     <li>authentication after vote has been confirmed: only {@code shortVoteCastReturnCode} is present.</li>
 * </ul>
 *
 * @param votesTexts              the votes' texts. Non-null during first authentication.
 * @param electionsTexts          the elections' texts as a json string. Non-null during first authentication.
 * @param shortChoiceReturnCodes  the short Choice Return Codes. Non-null after vote has been sent but before cast. Must be non-empty.
 * @param shortVoteCastReturnCode the short Vote Cast Return Code. Non-null after vote has been cast.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VoterMaterial(List<VoteTexts> votesTexts, List<ElectionTexts> electionsTexts, List<String> shortChoiceReturnCodes,
							String shortVoteCastReturnCode) {

	/**
	 * @throws IllegalArgumentException if {@code shortChoiceReturnCodes} is non-null but empty.
	 */
	public VoterMaterial {
		if (shortChoiceReturnCodes != null) {
			checkArgument(!shortChoiceReturnCodes.isEmpty(), "The list of short Choice Return Codes can not be empty.");
			shortChoiceReturnCodes = List.copyOf(shortChoiceReturnCodes);
		}
		checkArgument(!votesTexts.isEmpty() || !electionsTexts.isEmpty(), "There must be at least one vote texts or election texts.");
	}

	/**
	 * First authentication case.
	 *
	 * @throws NullPointerException if any parameter is null.
	 */
	public VoterMaterial(final List<VoteTexts> votesTexts, final List<ElectionTexts> electionsTexts) {
		this(checkNotNull(votesTexts), checkNotNull(electionsTexts), null, null);
	}

	/**
	 * Authentication after vote has been sent.
	 *
	 * @throws NullPointerException if any parameter is null.
	 */
	public VoterMaterial(final List<VoteTexts> votesTexts, final List<ElectionTexts> electionsTexts, final List<String> shortChoiceReturnCodes) {
		this(checkNotNull(votesTexts), checkNotNull(electionsTexts), checkNotNull(shortChoiceReturnCodes), null);
	}

	/**
	 * Authentication after vote has been confirmed.
	 *
	 * @throws NullPointerException if {@code shortVoteCastReturnCode} is null.
	 */
	public VoterMaterial(final String shortVoteCastReturnCode) {
		this(List.of(), List.of(), null, checkNotNull(shortVoteCastReturnCode));
	}

}
