/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {createFeatureSelector, createSelector} from '@ngrx/store';
import {SHARED_FEATURE_KEY, SharedState,} from '../reducer/shared-state.reducer';
import {Texts, VoterAnswers} from "@vp/util-types";

export const getSharedState =
	createFeatureSelector<SharedState>(SHARED_FEATURE_KEY);

export const getLoading = createSelector(
	getSharedState,
	(state: SharedState) => state.loading
);

export const getIsAuthenticated = createSelector(
	getSharedState,
	(state: SharedState) => state?.isAuthenticated
);

export const getBackendError = createSelector(
	getSharedState,
	(state: SharedState) => state.error
);

export const hasBackendError = createSelector(
	getSharedState,
	(state: SharedState) => !!state.error
);

export const getContests = createSelector(
	getSharedState,
	(state: SharedState) => state.ballot?.contests
);

export const getContestsUserData = createSelector(
	getSharedState,
	(state: SharedState) => state.ballotUserData?.contests
);

export const getContestsAndContestsUserData = createSelector(
	getContests,
	getContestsUserData,
	(contests, contestsUserData) => ({
		contests,
		contestsUserData,
	})
);

export const getVoteTexts = createSelector(
	getSharedState,
	(state: SharedState) => state.voteTexts
);

export const getElectionTexts = createSelector(
	getSharedState,
	(state: SharedState) => state.electionTexts
);

export const getTexts = createSelector(
	getVoteTexts,
	getElectionTexts,
	(voteTexts, electionTexts) => ({
		voteTexts: voteTexts,
		electionTexts: electionTexts,
	}) as Texts
);

export const getVoteAnswers = createSelector(
	getSharedState,
	(state: SharedState) => state.voteAnswers
);

export const getElectionAnswers = createSelector(
	getSharedState,
	(state: SharedState) => state.electionAnswers
);

export const getAnswers = createSelector(
	getVoteAnswers,
	getElectionAnswers,
	(voteAnswers, electionAnswers) => ({
		voteAnswers: voteAnswers,
		electionAnswers: electionAnswers,
	}) as VoterAnswers
);

export const getTextsAndAnswers = createSelector(
	getTexts,
	getAnswers,
	(texts, answers) => ({
		texts,
		answers,
	})
);

export const getConfig = createSelector(
	getSharedState,
	(state: SharedState) => state?.config
);

export const getChoiceReturnCodes = createSelector(
	getSharedState,
	(state: SharedState) => state.choiceReturnCodes
);

export const getVerifyData = createSelector(
	getChoiceReturnCodes,
	getContestsAndContestsUserData,
	getAnswers,
	(choiceReturnCodes, contestAndUserData) => ({
		choiceReturnCodes,
		contests: contestAndUserData.contests,
		contestsUserData: contestAndUserData.contestsUserData
	})
);

export const getVoteCastReturnCode = createSelector(
	getSharedState,
	(state: SharedState) => state.voteCastReturnCode
);

export const getSentButNotCast = createSelector(
	getSharedState,
	(state: SharedState) => state.sentButNotCast
);

export const getVoteCastedInPreviousSession = createSelector(
	getSharedState,
	(state: SharedState) => state.cast
);

export const getElectionEventId = createSelector(
	getSharedState,
	(state: SharedState) => state.config.electionEventId
);

export const getWriteInAlphabet = createSelector(
	getSharedState,
	(state: SharedState) => state.writeInAlphabet
);
