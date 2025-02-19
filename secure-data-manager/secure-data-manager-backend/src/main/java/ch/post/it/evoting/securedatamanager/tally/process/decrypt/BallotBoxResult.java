/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.decrypt;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record BallotBoxResult(String ballotBoxId, String description, Map<String, Integer> votesResults, Map<String, Integer> electionsResults,
							  Map<String, ImmutableList<String>> writeInsResults) {

	public BallotBoxResult {
		validateUUID(ballotBoxId);
		checkNotNull(description);
		checkNotNull(votesResults);
		checkNotNull(electionsResults);
		checkNotNull(writeInsResults);
	}
}
