/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

const {checkNotNull} = require("crypto-primitives-ts/lib/cjs/validation/preconditions");
const {Base64Service} = require("crypto-primitives-ts/lib/cjs/math/base64_service");
const {integerToByteArray} = require("crypto-primitives-ts/lib/cjs/conversions");

module.exports = (function () {
	'use strict';

	const base64Service = new Base64Service();

	/**
	 * Serializes a {@link GroupElement} to a standalone string.
	 *
	 * @param group {GqGroup}, the group to serialize. Must be not null.
	 * @returns {string} the serialized group.
	 */
	function serializeGqGroup(group) {
		checkNotNull(group);

		const object = {
			p: base64Service.base64Encode(integerToByteArray(group.p).value()),
			q: base64Service.base64Encode(integerToByteArray(group.q).value()),
			g: serializeGroupElement(group.generator)
		}
		return JSON.stringify(object);
	}

	/**
	 * Serializes a {@link GroupElement} to a standalone string, i.e. by itself it does not return a valid JSON. We consider the GroupElement as a
	 * primitive and not an object, hence it cannot be directly serialized to a JSON with this method.
	 *
	 * @param element {GroupElement}, the element to serialize. Must be not null.
	 * @returns {string} the serialized element.
	 */
	function serializeGroupElement(element) {
		checkNotNull(element);
		return base64Service.base64Encode(integerToByteArray(element.value).value());
	}

	/**
	 * Serializes an {@link ElGamalMultiRecipientMessage}.
	 *
	 * @param message {ElGamalMultiRecipientMessage}, the message to serialize.
	 * @returns {string} the serialized string.
	 */
	function serializeElGamalMultiRecipientMessage(message) {
		return JSON.stringify(message.stream().map(gqElement => serializeGroupElement(gqElement)));
	}

	/**
	 * Serializes an {@link ElGamalMultiRecipientCiphertext}.
	 *
	 * @param ciphertext {ElGamalMultiRecipientCiphertext}, the ciphertext to serialize.
	 * @returns {string} the serialized string.
	 */
	function serializeElGamalCiphertext(ciphertext) {
		const serializedPhis = ciphertext.phis.elements
			.map(phi => serializeGroupElement(phi));

		const object = {
			gamma: serializeGroupElement(ciphertext.gamma),
			phis: serializedPhis
		};

		return JSON.stringify(object);
	}

	/**
	 * Serializes an {@link ElGamalMultiRecipientPublicKey}.
	 *
	 * @param publicKey {ElGamalMultiRecipientPublicKey}, the public key to serialize.
	 * @returns {string} the serialized string.
	 */
	function serializeElGamalMultiRecipientPublicKey(publicKey) {
		return JSON.stringify(publicKey.stream().map(gqElement => serializeGroupElement(gqElement)));
	}

	/**
	 * Serializes an {@link ExponentiationProof}.
	 *
	 * @param proof {ExponentiationProof}, the proof to serialize.
	 * @returns {string} the serialized string.
	 */
	function serializeExponentiationProof(proof) {
		const object = {
			e: serializeGroupElement(proof.e),
			z: serializeGroupElement(proof.z)
		};

		return JSON.stringify(object);
	}

	/**
	 * Serializes a {@link PlaintextEqualityProof}.
	 *
	 * @param proof {PlaintextEqualityProof}, the proof to serialize.
	 * @returns {string} the serialized string.
	 */
	function serializePlaintextEqualityProof(proof) {
		const serializedZ = proof.z.elements
			.map(el => serializeGroupElement(el));

		const object = {
			e: serializeGroupElement(proof.e),
			z: serializedZ
		};

		return JSON.stringify(object);
	}

	return {
		serializeGqGroup: serializeGqGroup,
		serializeGroupElement: serializeGroupElement,
		serializeElGamalCiphertext: serializeElGamalCiphertext,
		serializeExponentiationProof: serializeExponentiationProof,
		serializePlaintextEqualityProof: serializePlaintextEqualityProof,
		serializeElGamalMultiRecipientMessage: serializeElGamalMultiRecipientMessage,
		serializeElGamalMultiRecipientPublicKey: serializeElGamalMultiRecipientPublicKey
	}
})();
