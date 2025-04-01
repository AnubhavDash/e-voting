/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {isVariantBallot} from '@vp/util-helpers';
import {StandardBallot, VariantBallot} from 'electoral-model';

const standardBallot = {
	ballotIdentification: 'test-standard-ballot-id',
	questionIdentification: 'test-standard-ballot-question-id',
} as unknown as StandardBallot;

const variantBallot = {
	ballotIdentification: 'test-variant-ballot-id',
	standardQuestions: []
} as unknown as VariantBallot;

describe('isVariantBallot', () => {
	it('should identify variant ballots correctly', () => {
		expect(isVariantBallot(standardBallot)).toBe(false);
		expect(isVariantBallot(variantBallot)).toBe(true);
	});
});
