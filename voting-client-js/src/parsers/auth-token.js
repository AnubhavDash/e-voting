/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/* jshint maxlen: 666  */

module.exports = (function () {
	'use strict';

	const validateAuthToken = function (authToken) {
		// verify authtoken structure
		const voterInformation = authToken.voterInformation;

		if (
			!authToken.id ||
			!voterInformation.votingCardId ||
			!voterInformation.ballotId ||
			!voterInformation.credentialId ||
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

		if (
			voterInformation.credentialId !== credentialId ||
			voterInformation.electionEventId !== electionEventId ||
			voterInformation.ballotId !== response.ballot.id ||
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
