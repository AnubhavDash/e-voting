/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {StandardBallot, VariantBallot} from 'electoral-model';

export function isVariantBallot(ballot: StandardBallot | VariantBallot): ballot is VariantBallot {
	return 'standardQuestions' in ballot;
}
