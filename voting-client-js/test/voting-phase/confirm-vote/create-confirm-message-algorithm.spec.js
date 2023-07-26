/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

/* jshint maxlen: 6666 */

const primitivesParamsParser = require("../../../src/services/primitives-params-service")
const createConfirmMessageAlgorithm = require("../../../src/voting-phase/confirm-vote/create-confirm-message-algorithm");
const authResponse = require('../../tools/data/authResponse.json');
const verificationCardSecretKeyBytes = require("../../tools/data/verificationCardSecretKeyBytes.json");
const {byteArrayToInteger} = require("crypto-primitives-ts/lib/cjs/conversions");
const {ZqElement} = require("crypto-primitives-ts/lib/cjs/math/zq_element");
const {ZqGroup} = require("crypto-primitives-ts/lib/cjs/math/zq_group");
const {ImmutableUint8Array} = require("crypto-primitives-ts/lib/cjs/immutable_uint8Array");

describe('Create confirm message algorithm', function () {

	const primitivesParams = primitivesParamsParser.parsePrimitivesParams(authResponse);
	const k_id = byteArrayToInteger(ImmutableUint8Array.from(verificationCardSecretKeyBytes));
	const verificationCardSecretKey = ZqElement.create(k_id, ZqGroup.sameOrderAs(primitivesParams.encryptionGroup));

	it('should generate a confirmation key', function () {

		const confirmationKey = createConfirmMessageAlgorithm.createConfirmMessage(
			{
				encryptionGroup: primitivesParams.encryptionGroup,
				electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
				characterLengthOfTheBallotCastingKey: 9
			},
			'712586677',
			verificationCardSecretKey
		);

		expect('76075754106469145505822676120610128985184230693768747931744846530368659193053845814088963137514486943244668960423007649240106' +
			'51381523880981092129508940291753090920672845953813478078057389250679554101945558393475634972701657149023436573742619100831750274976325' +
			'91518777851020496163693023833077759053241605187875314738166681089644927685456203036644662917320549609332558550371177143503940417978119' +
			'09794917353903484789881252587523445952030761286540422231170957021638098575207218781586089689427986191871335356079796796136792214676586' +
			'62085159877559105137512536216529114281023963028809817750819805169402827032151064938684906551102130593779510420057177830615476082534889' +
			'37025252089268013498560901785392548605949575865481074871655248633529319279994471324904329781107942814896745285023275131061391446776669' +
			'033022183678302021583175073250273153722957854345927522022487460979177161920004573947811370307260190441581294610086825080542363613')
			.toBe(confirmationKey.value.toString());
	});

	describe('should fail with', function () {

		const bck_length_error = "The ballot casting key length must be 9";
		const bck_numeric_error = "The ballot casting key must be a numeric value";

		const parameters = [
			{
				description: "a shorter ballot casting key",
				bck: "12345678",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error(bck_length_error)
			},
			{
				description: "a longer ballot casting key",
				bck: "1234567890",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error(bck_length_error)
			},
			{
				description: "a zero ballot casting key",
				bck: "000000000",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error("The ballot casting key must contain one non-zero element")
			},
			{
				description: "a non-numeric ballot casting key",
				bck: "1A3456789",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error(bck_numeric_error)
			},
			{
				description: "a space starting ballot casting key",
				bck: " 23456789",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error(bck_numeric_error)
			},
			{
				description: "a space ending ballot casting key",
				bck: "12345678 ",
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error(bck_numeric_error)
			},
			{
				description: "a null ballot casting key",
				bck: null,
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error()
			},
			{
				description: "a null verification card secret key",
				bck: '123456789',
				vcsk: null,
				context: {
					encryptionGroup: primitivesParams.encryptionGroup,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error()
			},
			{
				description: "a null encryption params",
				bck: 123456789,
				vcsk: verificationCardSecretKey,
				context: {
					encryptionGroup: null,
					electionEventId: authResponse.authenticationToken.voterAuthenticationData.electionEventId,
					characterLengthOfTheBallotCastingKey: 9
				},
				error: new Error()
			}
		];

		parameters.forEach((parameter) => {
			it(parameter.description, function () {
				expect(function () {
					createConfirmMessageAlgorithm.createConfirmMessage(
						parameter.context,
						parameter.bck,
						parameter.vcsk
					)
				}).toThrow(parameter.error);
			});
		});
	});

});


