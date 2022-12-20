/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/* global require */
/* global OV */

const XMLHttpRequest = XMLHttpRequest || require('xhr2');
const primitivesParamsParser = require("../parsers/primitives-params");
const getKeyAlgorithm = require("../algorithm/get-key");
const {validateUUID} = require("../validations/validations");

module.exports = (function () {
	'use strict';

	const Q = require('q');
	const config = require('./config.js');
	const session = require('./session.js');

	const jsrsasign = require('jsrsasign');

	const processTokensResponse = function (tokensResponse) {
		// verify and store authToken
		OV.parseTokenResponse(tokensResponse, session('credentialId'), config('electionEventId'));

		// store voting card id to validate it later against the authToken credentialId
		session('votingCardId', tokensResponse.authenticationToken.voterInformation.votingCardId);

		session('authenticationToken', tokensResponse.authenticationToken);
		session('verificationCardId', tokensResponse.authenticationToken.voterInformation.verificationCardId);

		// Primitives params
		const primitivesParams = primitivesParamsParser.parsePrimitivesParams(tokensResponse);
		session('primitivesParams', primitivesParams);

		// Retrieve the verification card secret key
		getKeyAlgorithm.getKey(
			{
				encryptionGroup: primitivesParams.encryptionGroup,
				electionEventId: validateUUID(tokensResponse.authenticationToken.voterInformation.electionEventId),
				verificationCardSetId: tokensResponse.authenticationToken.voterInformation.verificationCardSetId,
				electionPublicKey: primitivesParams.electionPublicKey,
				choiceReturnCodesEncryptionPublicKey: primitivesParams.choiceReturnCodesEncryptionPublicKey,
				encodedVotingOptions: primitivesParams.encodedVotingOptions,
				actualVotingOptions: primitivesParams.actualVotingOptions,
				ciSelections: primitivesParams.correctnessInformationSelections,
				ciVotingOptions: primitivesParams.correctnessInformationVotingOptions,
				characterLengthOfTheStartVotingKey: 24
			},
			session('startVotingKey'),
			tokensResponse.verificationCard.verificationCardKeystore,
			tokensResponse.verificationCard.id
		).then(
			verificationCardSecretKey => session('verificationCardSecretKey', verificationCardSecretKey)
		);

		// parse ballot as it comes in string format
		const ballot = JSON.parse(
			jsrsasign.jws.JWS.parse(tokensResponse.ballot.signature).payloadObj.objectToSign,
		);

		const ballotTexts = tokensResponse.ballotTextsSignature.map(function (item) {
			return JSON.parse(
				jsrsasign.jws.JWS.parse(item.signedObject).payloadObj.objectToSign,
			);
		});

		return {
			ballot: ballot,
			ballotTexts: ballotTexts,
			status: tokensResponse.votingCardState,
			validationError: tokensResponse.validationError,
		};
	};

	const processTokens = function (deferred, tokensResponse) {
		try {
			deferred.resolve(processTokensResponse(tokensResponse));
		} catch (e) {
			deferred.reject(e);
		}
	};

	// request ballot

	const requestBallot = function (startVotingKey) {

		const deferred = Q.defer();

		try {
			// derive startVotingKey

			const derived = OV.parseStartVotingKey(
				startVotingKey,
				config('electionEventId'),
			);
			session(
				'keystoreSymmetricEncryptionKey',
				derived.keystoreSymmetricEncryptionKey,
			);
			session('credentialId', derived.credentialId);
			session('startVotingKey', startVotingKey);

			// get the ballot

			const endpoint = config('endpoints.tokens')
				.replace('{tenantId}', config('tenantId'))
				.replace('{electionEventId}', config('electionEventId'));

			const xhr = new XMLHttpRequest();
			xhr.open('POST', config('host') + endpoint);
			xhr.onreadystatechange = function () {
				if (xhr.readyState === 4) {
					if (xhr.status === 200) {
						const response = JSON.parse(this.responseText);
						if (response.authenticationToken) {
							processTokens(deferred, response);
						} else {
							deferred.reject(response.validationError ? response : xhr.status);
						}
					} else {
						deferred.reject(xhr.status);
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
			xhr.send(
				JSON.stringify({
					credentialId: session('credentialId'),
				}),
			);
		} catch (e) {
			deferred.reject(e);
		}

		return deferred.promise;
	};

	return {
		requestBallot: requestBallot,
		processTokensResponse: processTokensResponse,
	};
})();
