/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.decrypt;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.election.VerificationCardSetContext;
import ch.post.it.evoting.evotinglibraries.domain.electoralmodel.StandardBallot;
import ch.post.it.evoting.evotinglibraries.domain.electoralmodel.VariantBallot;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.tally.TallyComponentVotesPayload;
import ch.post.it.evoting.securedatamanager.shared.process.ElectionEventContextPayloadService;
import ch.post.it.evoting.securedatamanager.tally.process.TallyComponentVotesService;

@Service
@ConditionalOnProperty("role.isTally")
public class ElectionEventResultService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ElectionEventResultService.class);
	private static final String IDENTIFICATION_DELIMITER = "|";
	private static final String IDENTIFICATION_SPLIT_REGEX = "\\|";

	private final TallyComponentVotesService tallyComponentVotesService;
	private final ElectionEventContextPayloadService electionEventContextPayloadService;

	public ElectionEventResultService(
			final TallyComponentVotesService tallyComponentVotesService,
			final ElectionEventContextPayloadService electionEventContextPayloadService) {
		this.tallyComponentVotesService = tallyComponentVotesService;
		this.electionEventContextPayloadService = electionEventContextPayloadService;
	}

	/**
	 * Retrieves the votes, elections and write-ins results for a given ballot box.
	 */
	public BallotBoxResult getBallotBoxResult(final String electionEventId, final String ballotBoxId) {
		// Election event context.
		final ElectionEventContextPayload electionEventContextPayload = electionEventContextPayloadService.load(electionEventId);
		final ElectionEventContext electionEventContext = electionEventContextPayload.getElectionEventContext();

		// Verification card set context.
		final ImmutableList<VerificationCardSetContext> verificationCardSetContexts = electionEventContext.verificationCardSetContexts();
		final VerificationCardSetContext verificationCardSetContext = verificationCardSetContexts.stream()
				.filter(v -> v.getBallotBoxId().equals(ballotBoxId))
				.collect(MoreCollectors.onlyElement());

		// Decoded votes and write-ins.
		final TallyComponentVotesPayload tallyComponentVotesPayload = tallyComponentVotesService.load(electionEventId, ballotBoxId);

		// Voting option occurrence.
		final Map<String, Integer> votingOptionOccurrence = computeVotingOptionOccurrence(tallyComponentVotesPayload.getDecodedVotes());

		// Vote results.
		final Map<String, Integer> votesResults = computeVotesResults(electionEventContext, verificationCardSetContext.getDomainsOfInfluence(),
				votingOptionOccurrence);
		LOGGER.debug("Successfully computed the votes results. [electionEventId: {}, ballotBoxId: {}]", electionEventId, ballotBoxId);

		// Election candidates results.
		final Map<String, Integer> electionCandidatesResults = computeElectionCandidatesResults(electionEventContext,
				verificationCardSetContext.getDomainsOfInfluence(), votingOptionOccurrence);
		LOGGER.debug("Successfully computed the election candidates results. [electionEventId: {}, ballotBoxId: {}]", electionEventId, ballotBoxId);

		// Election supplementary votes results.
		final Map<String, Integer> electionSupplementaryVotesResults = computeElectionSupplementaryVotesResults(electionEventContext,
				verificationCardSetContext.getDomainsOfInfluence(), tallyComponentVotesPayload.getDecodedVotes());
		LOGGER.debug("Successfully computed the election supplementary votes results. [electionEventId: {}, ballotBoxId: {}]", electionEventId,
				ballotBoxId);

		// The election results are the combination of the election candidates results and the election supplementary votes.
		// We can safely merge the two maps because the keys are unique.
		final Map<String, Integer> electionsResults = new HashMap<>();
		electionsResults.putAll(electionCandidatesResults);
		electionsResults.putAll(electionSupplementaryVotesResults);

		// Write-ins results.
		final Map<String, ImmutableList<String>> writeInsResults = computeWriteInsResults(electionEventContext,
				verificationCardSetContext.getDomainsOfInfluence(), tallyComponentVotesPayload.getDecodedVotes(),
				tallyComponentVotesPayload.getDecodedWriteIns());
		LOGGER.debug("Successfully computed the write-ins results. [electionEventId: {}, ballotBoxId: {}]", electionEventId, ballotBoxId);

		return new BallotBoxResult(ballotBoxId, verificationCardSetContext.getVerificationCardSetDescription(), votesResults, electionsResults,
				writeInsResults);
	}

	/**
	 * Computes the voting option occurrence based on the decoded votes.
	 * <p>
	 * The result is a map with the voting option identification as key and the number of occurrences of this key as value. The key is built using the
	 * two first elements of the actual voting option.
	 */
	private Map<String, Integer> computeVotingOptionOccurrence(final ImmutableList<ImmutableList<String>> decodedVotes) {
		return decodedVotes.stream()
				.flatMap(ImmutableList::stream)
				.collect(Collectors.toMap(
						actualVotingOption -> {
							final String[] identifications = actualVotingOption.split(IDENTIFICATION_SPLIT_REGEX);
							return identifications[0] + IDENTIFICATION_DELIMITER + identifications[1];
						},
						v -> 1,
						Integer::sum));
	}

	/**
	 * Computes the vote results based on the voting option occurrence map.
	 * <p>
	 * The result is a map with the vote identification as key and the number of occurrences of this vote as value. The key is built using the
	 * question identification and the answer identification.
	 */
	private Map<String, Integer> computeVotesResults(final ElectionEventContext electionEventContext,
			final ImmutableList<String> domainOfInfluences, final Map<String, Integer> votingOptionOccurrence) {

		return electionEventContext.votesTexts().stream()
				.filter(voteTexts -> domainOfInfluences.contains(voteTexts.domainOfInfluence()))
				.flatMap(voteTexts -> voteTexts.ballots().stream()) // Ballots
				.flatMap(ballot ->
						switch (ballot) {
							// Standard ballots.
							case final StandardBallot standardBallot -> standardBallot.getAnswers().stream()
									.map(answer -> buildIdentification(standardBallot.getQuestionIdentification(),
											answer.answerIdentification()));

							// Variant ballots.
							case final VariantBallot variantBallot -> Stream.concat(
									// Standard questions.
									variantBallot.getStandardQuestions().stream()
											.flatMap(standardQuestion -> standardQuestion.answers().stream()
													.map(answer -> buildIdentification(standardQuestion.questionIdentification(),
															answer.answerIdentification()))),
									// TieBreak questions.
									variantBallot.getTieBreakQuestions().stream()
											.flatMap(tieBreakQuestion -> tieBreakQuestion.answers().stream()
													.map(answer -> buildIdentification(tieBreakQuestion.questionIdentification(),
															answer.answerIdentification()))));
						})
				.collect(Collectors.toMap(
						identification -> identification,
						identification -> votingOptionOccurrence.getOrDefault(identification, 0)
				));
	}

	/**
	 * Computes the election candidates results based on the voting option occurrence map.
	 * <p>
	 * The result is a map with the candidate identification as key and the number of occurrences of this candidate as value. The key is built using
	 * the election identification and the candidate identification.
	 */
	private Map<String, Integer> computeElectionCandidatesResults(final ElectionEventContext electionEventContext,
			final ImmutableList<String> domainOfInfluences, final Map<String, Integer> votingOptionOccurrence) {
		return electionEventContext.electionsTexts().stream()
				.filter(electionTexts -> domainOfInfluences.contains(electionTexts.domainOfInfluence()))
				.flatMap(electionTexts -> electionTexts.electionsInformation().stream()) // Election information
				.flatMap(electionInformation -> {
					final String electionIdentification = electionInformation.election().electionIdentification();

					// Candidates votes.
					return electionInformation.candidates().stream()
							.map(candidate -> buildIdentification(electionIdentification, candidate.candidateIdentification()));

				})
				.collect(Collectors.toMap(
						identification -> identification,
						identification -> votingOptionOccurrence.getOrDefault(identification, 0)
				));
	}

	/**
	 * Computes the election supplementary votes results based on the decoded votes.
	 * <p>
	 * A supplementary vote is counted for a list if the voter has selected the list and one or more empty positions of the list.
	 * <p>
	 * The result is a map with the list identification as key and the number of supplementary votes for this list as value. The key is built using
	 * the election identification and the list identification.
	 */
	private Map<String, Integer> computeElectionSupplementaryVotesResults(final ElectionEventContext electionEventContext,
			final ImmutableList<String> domainOfInfluences, final ImmutableList<ImmutableList<String>> decodedVotes) {
		return electionEventContext.electionsTexts().stream()
				.filter(electionTexts -> domainOfInfluences.contains(electionTexts.domainOfInfluence()))
				.flatMap(electionTexts -> electionTexts.electionsInformation().stream()) // Election information
				.flatMap(electionInformation -> {
					final String electionIdentification = electionInformation.election().electionIdentification();

					// Empty positions list.
					final ImmutableList<String> emptyPositionIds = electionInformation.emptyList().emptyPositions().stream()
							.map(emptyPosition -> buildIdentification(electionIdentification, emptyPosition.emptyPositionIdentification()))
							.collect(ImmutableList.toImmutableList());

					return electionInformation.lists().stream()
							.map(list -> {
								final String listId = buildIdentification(electionIdentification, list.listIdentification());
								final int supplementaryVotes = decodedVotes.stream()
										.mapToInt(selectedActualVotingOptions -> countSupplementaryVotesForVoter(listId, emptyPositionIds,
												selectedActualVotingOptions))
										.sum();

								return Map.entry(listId, supplementaryVotes);
							});

				})
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	private int countSupplementaryVotesForVoter(final String listId, final ImmutableList<String> emptyPositionIds,
			final ImmutableList<String> selectedActualVotingOptions) {
		if (selectedActualVotingOptions.contains(listId)) {
			return (int) selectedActualVotingOptions.stream().filter(emptyPositionIds::contains).count();
		} else {
			return 0;
		}
	}

	/**
	 * Computes the write-ins results based on the decoded votes and decoded write-ins.
	 * <p>
	 * The result is a map with the write-ins candidate identification as key and the list of decoded write-ins for this write-ins candidate as value.
	 * The key is built using the election identification and the write-ins identification.
	 */
	private Map<String, ImmutableList<String>> computeWriteInsResults(final ElectionEventContext electionEventContext,
			final ImmutableList<String> domainOfInfluences, final ImmutableList<ImmutableList<String>> decodedVotes,
			final ImmutableList<ImmutableList<String>> decodedWriteIns) {

		return electionEventContext.electionsTexts().stream()
				.filter(electionTexts -> domainOfInfluences.contains(electionTexts.domainOfInfluence()))
				.flatMap(electionTexts -> electionTexts.electionsInformation().stream()) // Election information
				.filter(electionInformation -> electionInformation.election().writeInsAllowed())
				.flatMap(electionInformation -> {
					final String electionIdentification = electionInformation.election().electionIdentification();

					// WriteIns votes
					return electionInformation.writeInPositions().stream()
							.map(writeInCandidate -> {
								final String writeInId = buildIdentification(electionIdentification,
										writeInCandidate.writeInPositionIdentification());
								return Map.entry(writeInId, extractWriteIns(writeInCandidate.position(), writeInId, decodedVotes, decodedWriteIns));
							});

				})
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	private ImmutableList<String> extractWriteIns(final int position, final String writeInId, final ImmutableList<ImmutableList<String>> decodedVotes,
			final ImmutableList<ImmutableList<String>> decodedWriteIns) {
		return IntStream.range(0, decodedVotes.size())
				.filter(i -> decodedVotes.get(i).contains(writeInId))
				.mapToObj(i -> decodedWriteIns.get(i).get(position - 1))
				.collect(ImmutableList.toImmutableList());
	}

	private String buildIdentification(final String first, final String second) {
		return first + IDENTIFICATION_DELIMITER + second;
	}
}
