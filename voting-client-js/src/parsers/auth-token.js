/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/* jshint maxlen: 666  */

module.exports = (function () {
	'use strict';

	const jsrsasign = require('jsrsasign');

	const validateAuthToken = function (authToken) {
		// verify authtoken structure
		const voterInformation = authToken.voterInformation;

		if (
			!authToken.id ||
			!voterInformation.votingCardId ||
			!voterInformation.ballotId ||
			!voterInformation.credentialId ||
			!voterInformation.ballotBoxId ||
			!voterInformation.verificationCardId ||
			!voterInformation.verificationCardSetId ||
			!voterInformation.votingCardSetId
		) {
			throw new Error('TOKEN_ERROR');
		}
	};

	const validateAuthTokenResponse = function (
		response,
		credentialId,
		electionEventId,
	) {
		const authToken = response.authenticationToken;
		const voterInformation = authToken.voterInformation;

		// verify authentication structure

		validateAuthToken(authToken);

		// parse ballot as it comes in string format
		const ballot = JSON.parse(jsrsasign.jws.JWS.parse(response.ballot.signature).payloadObj.objectToSign);

		if (
			voterInformation.credentialId !== credentialId ||
			voterInformation.electionEventId !== electionEventId ||
			voterInformation.ballotId !== ballot.id ||
			voterInformation.ballotBoxId !== response.ballotBox.id ||
			voterInformation.verificationCardId !== response.verificationCard.id
		) {
			throw new Error('TOKEN_ERROR');
		}
	};

	return {
		validateAuthTokenResponse: validateAuthTokenResponse,
		validateAuthToken: validateAuthToken,
	};
})();
