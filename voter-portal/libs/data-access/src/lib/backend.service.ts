/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {
	AuthenticateVoterResponse,
	ShortChoiceReturnCode,
	Voter,
	VoterAnswers,
	VoterPortalConfig
} from '@vp/util-types';

export abstract class BackendService {
	/**
	 * @throws BackendError
	 */
	abstract authenticateVoter(
		voter: Voter,
		config: VoterPortalConfig
	): Promise<AuthenticateVoterResponse>;

	abstract sendVote(
		answers: VoterAnswers,
	): Promise<ShortChoiceReturnCode[]>;

	abstract confirmVote(confirmationKey: string): Promise<string>;

	abstract isBrowserCompatible(): Promise<boolean>;

	abstract configureVoterPortal(electionEventId: string): Promise<VoterPortalConfig>;
}
