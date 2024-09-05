/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {RandomInt} from '@vp/util-testing';
import {
	AuthenticateVoterResponse,
	BackendConfig,
	BackendError,
	ElectionTexts,
	ErrorStatus,
	isStandardBallot,
	isVariantBallot,
	Texts,
	Voter,
	VoterAnswers,
	VoteTexts,
	VotingCardState,
} from '@vp/util-types';
import {firstValueFrom, of} from 'rxjs';
import {delay, map} from 'rxjs/operators';
import {BackendService} from '../backend.service';
import * as mockVoteTexts from './mock-vote-texts.json';
import * as mockElectionTexts from './mock-election-texts.json';

function generateId(length: number) {
	return Array.from({length}, () => RandomInt(10)).join('');
}

function throwBackendError(errorProperties: object) {
	const backendError = new BackendError();
	Object.assign(backendError, errorProperties);
	throw backendError;
}

class MockOvBackendService implements BackendService {
	get texts(): Texts {
		return {
			voteTexts: mockVoteTexts as VoteTexts[],
			electionTexts: mockElectionTexts as ElectionTexts[]
		} as Texts;
	}

	async authenticateVoter(
		// eslint-disable-next-line @typescript-eslint/no-unused-vars
		voter: Voter,
		config: BackendConfig
	): Promise<AuthenticateVoterResponse> {
		if (voter.startVotingKey.startsWith('s')) {
			const verifyResponse$ = of({
				votingCardState: VotingCardState.Sent,
				voteTexts: this.texts.voteTexts,
				electionTexts: this.texts.electionTexts,
				writeInAlphabet: '',
				choiceReturnCodes: this.getChoiceReturnCodes(),
			}).pipe(delay(500));

			return firstValueFrom(verifyResponse$);
		}

		if (voter.startVotingKey.startsWith('c')) {
			const confirmResponse$ = of({
				votingCardState: VotingCardState.Confirmed,
				voteCastReturnCode: generateId(8),
			}).pipe(delay(500));

			return firstValueFrom(confirmResponse$);
		}

		const chooseResponse$ = of({
			votingCardState: VotingCardState.Initial, voteTexts: this.texts.voteTexts,
			electionTexts: this.texts.electionTexts,
			writeInAlphabet: '',
		}).pipe(
			map((ballot) => {
				if (voter.startVotingKey.substring(2, 3) === 'r') {
					throwBackendError({
						numberOfRemainingAttempts: 3,
						errorStatus: ErrorStatus.ExtendedFactorInvalid,
					});
				} else if (voter.startVotingKey.substring(2, 3) === 'b') {
					throwBackendError({
						errorStatus: ErrorStatus.StartVotingKeyInvalid,
					});
				}

				return ballot;
			}),
			delay(500)
		);

		return firstValueFrom(chooseResponse$);
	}

	async sendVote(
		answers: VoterAnswers
	): Promise<string[]> {
		const choiceReturnCodes$ = of(this.getChoiceReturnCodes()).pipe(
			delay(3000),
			map((sendVoteResponse) => {
				return sendVoteResponse;
			})
		);

		return firstValueFrom(choiceReturnCodes$);
	}

	confirmVote(confirmationKey: string): Promise<string> {
		const confirmationCode$ = of(generateId(8)).pipe(
			delay(500),
			map((voteCastReturnCode) => {
				if (confirmationKey.startsWith('9')) {
					throwBackendError({
						errorStatus: ErrorStatus.ConnectionError,
					});
				} else if (confirmationKey.startsWith('8')) {
					throwBackendError({
						numberOfRemainingAttempts: 3,
						errorStatus: ErrorStatus.ConfirmationAttemptsExceeded,
					});
				}
				return voteCastReturnCode;
			})
		);

		return firstValueFrom(confirmationCode$);
	}

	private getChoiceReturnCodes(): string[] {
		const numChoiceCodesForVotes: number = this.texts.voteTexts?.flatMap(voteText => {
			return voteText.ballots.flatMap(ballot => {
				if (isStandardBallot(ballot)) {
					return ballot.answers.length;
				} else if (isVariantBallot(ballot)) {
					return ballot.standardQuestions.flatMap(question => question.answers).length
						+ (ballot.tieBreakQuestions?.flatMap(question => question.answers).length ?? 0);
				} else {
					return 0;
				}
			})
		}).reduce((acc, curr) => acc + curr, 0) ?? 0;

		const numChoiceCodesForElections: number = this.texts.electionTexts?.flatMap(electionText => {
			return electionText.electionsInformation.flatMap(electionInformation => {
				const electionWithLists: number = electionInformation.lists ? 1 : 0;
				return electionInformation.election.numberOfMandates + electionWithLists;
			})
		}).reduce((acc, curr) => acc + curr, 0) ?? 0;

		const choices: string[] = [];
		for (let i = 0; i < numChoiceCodesForVotes + numChoiceCodesForElections; i++) {
			choices.push(generateId(4));
		}
		return choices;
	}

	isBrowserCompatible(): Promise<boolean> {
		return Promise.resolve(false);
	}
}

export {MockOvBackendService as OvBackendService};
