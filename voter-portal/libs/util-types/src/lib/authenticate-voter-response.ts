/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {ElectionTexts, VoteTexts} from "./texts";

export type AuthenticateVoterResponse =
	| AuthenticateVoterResponseForUnsentVote
	| AuthenticateVoterResponseForSentVote
	| AuthenticateVoterResponseForCastVote;

export interface AuthenticateVoterResponseForUnsentVote
	extends AuthenticateVoterResponseBase {
	voteTexts?: VoteTexts[];
	electionTexts?: ElectionTexts[];
	writeInAlphabet: string;
}

export interface AuthenticateVoterResponseForSentVote
	extends AuthenticateVoterResponseBase {
	voteTexts?: VoteTexts[];
	electionTexts?: ElectionTexts[];
	writeInAlphabet: string;
	choiceReturnCodes: string[];
}

export interface AuthenticateVoterResponseForCastVote
	extends AuthenticateVoterResponseBase {
	voteCastReturnCode: string;
}

interface AuthenticateVoterResponseBase {
	votingCardState: VotingCardState;
}

export enum VotingCardState {
	Initial = 'INITIAL',
	Sent = 'SENT',
	Confirmed = 'CONFIRMED',
}
