/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

const {GqGroup} = require("crypto-primitives-ts/lib/cjs/math/gq_group");
const {GqElement} = require("crypto-primitives-ts/lib/cjs/math/gq_element");
const {checkNotNull} = require("crypto-primitives-ts/lib/cjs/validation/preconditions");
const {Base64Service} = require("crypto-primitives-ts/lib/cjs/math/base64_service");
const {ImmutableBigInteger} = require("crypto-primitives-ts/lib/cjs/immutable_big_integer");
const {ElGamalMultiRecipientPublicKey} = require("crypto-primitives-ts/lib/cjs/elgamal/elgamal_multi_recipient_public_key");
const {byteArrayToInteger} = require("crypto-primitives-ts/lib/cjs/conversions");
const {ImmutableUint8Array} = require("crypto-primitives-ts/lib/cjs/immutable_uint8Array");

module.exports = (function () {
	'use strict';

	const base64Service = new Base64Service();

	/**
	 * Deserializes an {@link ImmutableBigInteger}.
	 *
	 * @param element {string}, the element to deserialize. Must be not null.
	 * @returns {ImmutableBigInteger} the deserialized {ImmutableBigInteger}.
	 */
	function deserializeImmutableBigInteger(element) {
		checkNotNull(element);

		return byteArrayToInteger(ImmutableUint8Array.from(base64Service.base64Decode(element)));
	}

	/**
	 * Deserializes a {@link GqGroup}.
	 *
	 * @param element {string}, the element to deserialize. Must be not null.
	 * @returns {GqGroup} the deserialized GqGroup.
	 */
	function deserializeGqGroup(element) {
		checkNotNull(element);
		const p = deserializeImmutableBigInteger(element.p);
		const q = deserializeImmutableBigInteger(element.q);
		const g = deserializeImmutableBigInteger(element.g);
		return new GqGroup(p, q, g);
	}

	/**
	 * Deserializes a {@link GqElement}.
	 *
	 * @param element {string}, the element to deserialize. Must be not null.
	 * @param gqGroup {GqGroup}, the GqGroup. Must be not null.
	 * @returns {GqElement} the deserialized {GqElement}.
	 */
	function deserializeGqElement(element, gqGroup) {
		checkNotNull(element);
		checkNotNull(gqGroup);
		return GqElement.fromValue(deserializeImmutableBigInteger(element), gqGroup)
	}

	/**
	 * Deserializes an {@link ElGamalMultiRecipientPublicKey}.
	 *
	 * @param element {string[]}, the element to deserialize. Must be not null.
	 * @param gqGroup {GqGroup}, the GqGroup. Must be not null.
	 * @returns {ElGamalMultiRecipientPublicKey} the deserialized {ElGamalMultiRecipientPublicKey}.
	 */
	function deserializeElGamalMultiRecipientPublicKey(element, gqGroup) {
		checkNotNull(element);
		checkNotNull(gqGroup);
		return new ElGamalMultiRecipientPublicKey(element.map(gqElement => deserializeGqElement(gqElement, gqGroup)));
	}

	return {
		deserializeGqGroup: deserializeGqGroup,
		deserializeGqElement: deserializeGqElement,
		deserializeImmutableBigInteger: deserializeImmutableBigInteger,
		deserializeElGamalMultiRecipientPublicKey: deserializeElGamalMultiRecipientPublicKey
	}
})();
