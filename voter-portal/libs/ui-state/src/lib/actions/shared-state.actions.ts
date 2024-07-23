/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {createActionGroup, emptyProps, props} from '@ngrx/store';
import {BackendConfig, BackendError, ElectionTexts, Voter, VoterAnswers, VoteTexts,} from '@vp/util-types';

export const LanguageSelectorActions = createActionGroup({
	source: 'Language Selector',
	events: {
		'Language Clicked': props<{ lang: string }>(),
	},
});

export const LegalTermsActions = createActionGroup({
	source: 'Legal Terms Page',
	events: {
		'Agree Clicked': props<{ config: BackendConfig }>(),
	},
});

export const StartVotingActions = createActionGroup({
	source: 'Start Voting Page',
	events: {
		'Start Clicked': props<{ voter: Voter }>(),
		'Texts Loaded': props<{
			voteTexts: VoteTexts[] | undefined,
			electionTexts: ElectionTexts[] | undefined,
			writeInAlphabet: string
		}>(),
		'Choice Return Codes Loaded': props<{
			choiceReturnCodes: string[];
			voteTexts: VoteTexts[] | undefined;
			electionTexts: ElectionTexts[] | undefined;
			writeInAlphabet: string;
		}>(),
		'Vote Cast Return Code Loaded': props<{ voteCastReturnCode: string }>(),
		'Authentication Failed': props<{ error: BackendError }>(),
	},
});

export const ChooseActions = createActionGroup({
	source: 'Choose Page',
	events: {
		'Voter Answers Changes': props<{ voterAnswers: VoterAnswers }>(),
		'Review Clicked': emptyProps(),
	},
});

export const ReviewActions = createActionGroup({
	source: 'Review Page',
	events: {
		'Seal Vote Clicked': emptyProps(),
		'Seal Vote Canceled': emptyProps(),
		'Sealed Vote Loaded': props<{ choiceReturnCodes: string[] }>(),
		'Sealed Vote Load Failed': props<{ error: BackendError }>(),
	},
});

export const VerifyActions = createActionGroup({
	source: 'Review Page',
	events: {
		'Cast Vote Clicked': props<{ confirmationKey: string }>(),
		'Cast Vote Loaded': props<{ voteCastReturnCode: string }>(),
		'Cast Vote Load Failed': props<{ error: BackendError }>(),
	},
});

export const SharedActions = createActionGroup({
	source: 'Generic',
	events: {
		'Logged out': emptyProps(),
		'Server Error Cleared': emptyProps(),
	},
});
