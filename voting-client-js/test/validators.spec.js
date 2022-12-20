/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/* global OV */
/* jshint maxlen: 6666 */

describe('Validators api', function () {
	'use strict';

	const TD = require('./tools/data/testdata.json');

	it('should parse a start voting key', function () {
		const testKey = TD.startVotingKey;
		const eeid = TD.eventId;
		const expected = {
			credentialId: TD.infoResponse.credentialId,
			keystoreSymmetricEncryptionKey: '4df144b2c04b0b45ec1035adbba89e22',
		};
		expect(OV.parseStartVotingKey(testKey, eeid)).toEqual(expected);
	});
});
