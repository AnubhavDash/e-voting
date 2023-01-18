/*
 * (c) Copyright 2023 Swiss Post Ltd
 */

/* global OV */
/* jshint maxlen: 6666 */

const deriveCredentialIdAlgorithm = require("../../src/algorithm/derive-credential-id");

describe('Derive credentialId algorithm', function () {

	const electionEventId = '34caee78ed3d4cf981ca06b659f558eb';
	const startVotingKey = '4d65ej2adb4ia6ghhzb52kg6';
	const credentialId = '2239523967BF50E3AFC98D89A83354FC';

	it('should return expected credentialId', async function () {
		deriveCredentialIdAlgorithm.deriveCredentialId(
			electionEventId,
			startVotingKey
		).then(actualCredentialId => expect(credentialId).toBe(actualCredentialId));
	}, 30000);

});


