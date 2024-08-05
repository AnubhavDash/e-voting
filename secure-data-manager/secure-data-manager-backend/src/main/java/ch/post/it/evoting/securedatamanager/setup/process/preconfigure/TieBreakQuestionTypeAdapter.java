/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.process.preconfigure;

import java.util.Comparator;
import java.util.List;

import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.BallotQuestionType.BallotQuestionInfo;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.TieBreakQuestionType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.TiebreakAnswerType;

/**
 * Adapter for {@link TieBreakQuestionType}.
 */
public final class TieBreakQuestionTypeAdapter implements QuestionType {

	final TieBreakQuestionType tieBreakQuestionType;

	public TieBreakQuestionTypeAdapter(final TieBreakQuestionType tieBreakQuestionType) {
		this.tieBreakQuestionType = tieBreakQuestionType;
	}

	@Override
	public String getQuestionIdentification() {
		return tieBreakQuestionType.getQuestionIdentification();
	}

	@Override
	public List<BallotQuestionInfo> getBallotQuestionInfo() {
		return tieBreakQuestionType.getBallotQuestion().getBallotQuestionInfo().stream()
				.sorted(Comparator.comparing(BallotQuestionInfo::getLanguage))
				.toList();
	}

	@Override
	public String getQuestionNumber() {
		return tieBreakQuestionType.getQuestionNumber();
	}

	@Override
	public int getQuestionPosition() {
		return tieBreakQuestionType.getQuestionPosition();
	}

	@Override
	public List<AnswerType> getAnswer() {
		return tieBreakQuestionType.getAnswer().stream()
				.sorted(Comparator.comparing(TiebreakAnswerType::getAnswerPosition))
				.<AnswerType>map(TiebreakAnswerTypeAdapter::new)
				.toList();
	}
}
