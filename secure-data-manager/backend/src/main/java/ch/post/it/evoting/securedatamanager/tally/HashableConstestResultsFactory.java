/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import java.util.List;

import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableBigInteger;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.securedatamanager.HashableUtils;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.BallotBoxType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.BallotElectionType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.BallotVoteType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.CountingCircleType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.DomainOfInfluenceType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.ElectionType;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.Results;
import ch.post.it.evoting.securedatamanager.evotingdecrypt.VoteType;

public interface HashableConstestResultsFactory {
	static Hashable fromResults(final Results results) {
		return HashableList.of(
				HashableString.from(results.getContestIdentification()),
				HashableBigInteger.from(results.getCastBallots()),
				HashableConstestResultsFactory.fromBallotBoxes(results.getBallotsBox())
		);
	}

	private static Hashable fromBallotBoxes(final List<BallotBoxType> ballotBoxes) {
		return ballotBoxes.stream().map(HashableConstestResultsFactory::fromBallotBox).collect(HashableList.toHashableList());
	}

	private static Hashable fromBallotBox(final BallotBoxType ballotBox) {
		return HashableList.of(
				HashableString.from(ballotBox.getBallotBoxIdentification()),
				HashableConstestResultsFactory.fromCountingCircles(ballotBox.getCountingCircle())
		);
	}

	private static Hashable fromCountingCircles(final List<CountingCircleType> countingCircles) {
		return countingCircles.stream().map(HashableConstestResultsFactory::fromCountingCircle).collect(HashableList.toHashableList());
	}

	private static Hashable fromCountingCircle(final CountingCircleType countingCircle) {
		return HashableList.of(
				HashableString.from(countingCircle.getCountingCircleIdentification()),
				HashableConstestResultsFactory.fromDomainsOfInfluence(countingCircle.getDomainOfInfluence())
		);
	}

	private static Hashable fromDomainsOfInfluence(final List<DomainOfInfluenceType> domainsOfInfluence) {
		return domainsOfInfluence.stream().map(HashableConstestResultsFactory::fromDomainOfInfluence).collect(HashableList.toHashableList());
	}

	private static Hashable fromDomainOfInfluence(final DomainOfInfluenceType domainOfInfluence) {
		return HashableList.of(
				HashableString.from(domainOfInfluence.getDomainOfInfluenceIdentification()),
				HashableConstestResultsFactory.fromVotes(domainOfInfluence.getVote()),
				HashableConstestResultsFactory.fromElections(domainOfInfluence.getElection())
		);
	}

	private static Hashable fromVotes(final List<VoteType> votes) {
		return votes.stream().map(HashableConstestResultsFactory::fromVote).collect(HashableList.toHashableList());
	}

	private static Hashable fromVote(final VoteType vote) {
		return HashableList.of(
				HashableString.from(vote.getVoteIdentification()),
				HashableConstestResultsFactory.fromBallotVotes(vote.getBallot())
		);
	}

	private static Hashable fromBallotVotes(final List<BallotVoteType> ballots) {
		return ballots.stream().map(HashableConstestResultsFactory::fromBallotVote).collect(HashableList.toHashableList());
	}

	private static Hashable fromBallotVote(final BallotVoteType ballot) {
		return ballot.getChosenAnswerIdentification().stream().collect(HashableUtils.stringsToHashableList());
	}

	private static Hashable fromElections(final List<ElectionType> elections) {
		return elections.stream().map(HashableConstestResultsFactory::fromElection).collect(HashableList.toHashableList());
	}

	private static Hashable fromElection(final ElectionType election) {
		return HashableList.of(
				HashableString.from(election.getElectionIdentification()),
				HashableConstestResultsFactory.fromBallotElections(election.getBallot())
		);
	}

	private static Hashable fromBallotElections(final List<BallotElectionType> ballots) {
		return ballots.stream().map(HashableConstestResultsFactory::fromBallotElection).collect(HashableList.toHashableList());
	}

	private static Hashable fromBallotElection(final BallotElectionType electionBallot) {
		return HashableList.of(
				HashableString.from(electionBallot.getChosenListIdentification() != null ?
						electionBallot.getChosenListIdentification() :
						"no chosenListIdentification value"),
				electionBallot.getChosenCandidateListIdentification().stream().collect(HashableUtils.stringsToHashableList()),
				electionBallot.getChosenCandidateIdentification().stream().collect(HashableUtils.stringsToHashableList()),
				electionBallot.getChosenWriteInsCandidateValue().stream().collect(HashableUtils.stringsToHashableList())
		);
	}

}

