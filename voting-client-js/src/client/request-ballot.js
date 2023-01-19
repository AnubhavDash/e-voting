/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/* global require */
/* global OV */

const XMLHttpRequest = XMLHttpRequest || require('xhr2');
const primitivesParamsParser = require("../parsers/primitives-params");
const getKeyAlgorithm = require("../algorithm/get-key");
const {validateUUID} = require("../validations/validations");
const config = require("./config");

module.exports = (function () {
	'use strict';

	const Q = require('q');
	const config = require('./config.js');
	const session = require('./session.js');

	// lenient json parse
	const jsonparse = function (x) {
		try {
			return JSON.parse(x);
		} catch (ignore) {
			return {};
		}
	};

	const processAuthenticationResponse = function (authenticationResponse) {
		session('voterInformation', authenticationResponse.voterInformation);

		// Primitives params
		const primitivesParams = primitivesParamsParser.parsePrimitivesParams(authenticationResponse);
		session('primitivesParams', primitivesParams);

		// Retrieve the verification card secret key
		getKeyAlgorithm.getKey(
			{
				encryptionGroup: primitivesParams.encryptionGroup,
				electionEventId: validateUUID(authenticationResponse.voterInformation.electionEventId),
				verificationCardSetId: authenticationResponse.voterInformation.verificationCardSetId,
				electionPublicKey: primitivesParams.electionPublicKey,
				choiceReturnCodesEncryptionPublicKey: primitivesParams.choiceReturnCodesEncryptionPublicKey,
				encodedVotingOptions: primitivesParams.encodedVotingOptions,
				actualVotingOptions: primitivesParams.actualVotingOptions,
				ciSelections: primitivesParams.correctnessInformationSelections,
				ciVotingOptions: primitivesParams.correctnessInformationVotingOptions,
				characterLengthOfTheStartVotingKey: 24
			},
			session('startVotingKey'),
			authenticationResponse.verificationCard.verificationCardKeystore,
			authenticationResponse.verificationCard.id
		).then(
			verificationCardSecretKey => session('verificationCardSecretKey', verificationCardSecretKey)
		);

		return {
			ballot: authenticationResponse.ballot,
			ballotTexts: authenticationResponse.ballotTexts,
			status: authenticationResponse.votingCardState,
			validationError: authenticationResponse.validationError,
		};
	};

	const processResponse = function (deferred, authenticationResponse) {
		try {
			deferred.resolve(processAuthenticationResponse(authenticationResponse));
		} catch (e) {
			deferred.reject(e);
		}
	};

	// request ballot

	const requestBallot = function (startVotingKey) {

		const deferred = Q.defer();

		// derive startVotingKey

		const derived = OV.parseStartVotingKey(
			startVotingKey,
			config('electionEventId'),
		);
		session('credentialId', derived.credentialId);
		session('startVotingKey', startVotingKey);

		// get the ballot

		const endpoint = config('endpoints.authenticate')
			.replace('{electionEventId}', config('electionEventId'))
			.replace('{credentialId}', derived.credentialId);

		const xhr = new XMLHttpRequest();
		xhr.open('GET', config('host') + endpoint);
		xhr.onreadystatechange = function () {
			if (xhr.readyState === 4) {
				if (xhr.status === 200) {
					processResponse(deferred, JSON.parse(this.responseText));
				} else {
					let response = jsonparse(this.responseText);
					if (!response || typeof response !== 'object') {
						response = {};
					}
					response.httpStatus = xhr.status;
					response.httpStatusText = xhr.statusText;
					deferred.reject(response);
				}
			}
		};
		xhr.onerror = function () {
			try {
				deferred.reject(xhr.status);
			} catch (e) {
				//This block is intentionally left blank
			}
		};

		xhr.setRequestHeader('Accept', 'application/json');
		xhr.setRequestHeader('Content-Type', 'application/json;charset=UTF-8');
		xhr.send();

		return deferred.promise;
	};

	return {
		requestBallot: requestBallot,
		processTokensResponse: processAuthenticationResponse,
	};
})();
