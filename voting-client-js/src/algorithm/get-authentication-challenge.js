/*
 * (c) Copyright 2023 Swiss Post Ltd
 */

const {validateUUID, validateBase32StringWithoutPadding, validateExtendedAuthenticationFactor} = require("../validations/validations");
const {checkArgument, checkNotNull} = require("crypto-primitives-ts/lib/cjs/validation/preconditions");
const {deriveCredentialId} = require("./derive-credential-id");
const {deriveBaseAuthenticationChallenge} = require("./derive-base-authentication-challenge");
const {cutToBitLength} = require("crypto-primitives-ts/lib/cjs/arrays");
const {HashService} = require("crypto-primitives-ts/lib/cjs/hashing/hash_service");
const {ImmutableUint8Array} = require("crypto-primitives-ts/lib/cjs/immutable_uint8Array");
const {Argon2Service} = require("crypto-primitives-ts/lib/cjs/hashing/argon2_service");
const {Argon2Profile} = require("crypto-primitives-ts/lib/cjs/hashing/argon2_profile");
const {stringToByteArray, integerToByteArray} = require("crypto-primitives-ts/lib/cjs/conversions");
const {Base64Service} = require("crypto-primitives-ts/lib/cjs/math/base64_service");
const {FailedValidationError} = require("../validations/failed_validation_error");
const {ImmutableBigInteger} = require("crypto-primitives-ts/lib/cjs/immutable_big_integer");
const {CHARACTER_LENGTH_OF_START_VOTING_KEY} = require("./constants");

module.exports = (function () {
	'use strict';

	const AUTHENTICATION_STEPS = ["authenticateVoter", "sendVote", "confirmVote"];

	async function getAuthenticationChallenge(
		electionEventId,
		authenticationStep,
		startVotingKey,
		extendedAuthenticationFactor
	) {
		const ee = validateUUID(electionEventId);
		const authStep = checkNotNull(authenticationStep);
		checkArgument(AUTHENTICATION_STEPS.includes(authenticationStep), "The authentication step must be one of the valid values.")
		const l_SVK = CHARACTER_LENGTH_OF_START_VOTING_KEY;
		const SVK_id = validateBase32StringWithoutPadding(startVotingKey, l_SVK);
		const EA_id = validateExtendedAuthenticationFactor(extendedAuthenticationFactor);

		const hashService = new HashService();
		const argon2Service = new Argon2Service(Argon2Profile.LESS_MEMORY);
		const base64Service = new Base64Service();

		const credentialID_id = await deriveCredentialId(ee, SVK_id);
		const hAuth_id = await deriveBaseAuthenticationChallenge(ee, SVK_id, EA_id);
		const TS = getTimeStamp();
		const T = Math.floor(TS / 30);
		const salt_id = cutToBitLength(hashService.recursiveHash(ee, credentialID_id, "derAuth", authStep), 128);
		const bhhAuth_id = await argon2Service.getArgon2id(ImmutableUint8Array.from([...stringToByteArray(hAuth_id).value(), ...integerToByteArray(ImmutableBigInteger.fromNumber(T)).value()]), salt_id);
		const hhAuth_id = base64Service.base64Encode(bhhAuth_id.value());

		return {
			credentialID_id: credentialID_id,
			hhAuthID_id: hhAuth_id
		}
	}

	/**
	 * Gets a time stamp of the current UNIX time in seconds.
	 *
	 * @return {number} the number of seconds passed since 1 January 1970
	 */
	const getTimeStamp = function () {
		return Math.floor(Date.now() / 1000);
	}

	return {
		getAuthenticationChallenge: getAuthenticationChallenge
	}
})();
