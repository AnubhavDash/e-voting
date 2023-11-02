/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.configuration.setupvoting;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SignatureException;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponent.ElectionEventService;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.configuration.ControlComponentPublicKeysPayload;
import ch.post.it.evoting.evotinglibraries.domain.election.ControlComponentPublicKeys;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

@Service
public class KeyGenerationProcessor {

	private static final Logger LOGGER = LoggerFactory.getLogger(KeyGenerationProcessor.class);

	private final ObjectMapper objectMapper;
	private final KeyGenerationService keyGenerationService;
	private final ElectionEventService electionEventService;
	private final SignatureKeystore<Alias> signatureKeystoreService;

	@Value("${nodeID}")
	private int nodeId;

	KeyGenerationProcessor(final ObjectMapper objectMapper,
			final KeyGenerationService keyGenerationService,
			final ElectionEventService electionEventService,
			final SignatureKeystore<Alias> signatureKeystoreService) {
		this.objectMapper = objectMapper;
		this.keyGenerationService = keyGenerationService;
		this.electionEventService = electionEventService;
		this.signatureKeystoreService = signatureKeystoreService;
	}

	public ControlComponentPublicKeysPayload generateKeysPayload(
			final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);

		final String electionEventId = controlComponentKeyGenerationRequestPayload.electionEventId();

		// Validate election does not already exist.
		checkState(!electionEventService.exists(electionEventId), "The election already exists. [electionEventId: %s]", electionEventId);

		// Save the encryption parameters.
		electionEventService.save(electionEventId, controlComponentKeyGenerationRequestPayload.encryptionParameters());
		LOGGER.info("Saved encryption parameters. [electionEventId: {}, nodeId: {}]", electionEventId, nodeId);

		// Generate ccrj and ccmj keys.
		final GqGroup encryptionParameters = controlComponentKeyGenerationRequestPayload.encryptionParameters();
		final ControlComponentPublicKeys controlComponentPublicKeys = keyGenerationService.generateCCKeys(electionEventId, encryptionParameters);

		// Create and sign payload.
		final ControlComponentPublicKeysPayload controlComponentPublicKeysPayload = new ControlComponentPublicKeysPayload(encryptionParameters,
				electionEventId, controlComponentPublicKeys);
		controlComponentPublicKeysPayload.setSignature(generateResponsePayloadSignature(controlComponentPublicKeysPayload));

		LOGGER.info("Successfully signed control component public keys payload. [electionEventId: {}, nodeId: {}]", electionEventId, nodeId);

		return controlComponentPublicKeysPayload;
	}

	public String getContextId(final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);

		return controlComponentKeyGenerationRequestPayload.electionEventId();
	}

	public ControlComponentKeyGenerationRequestPayload deserializeRequest(final byte[] messageBytes) {
		checkNotNull(messageBytes);
		final byte[] messageBytesCopy = Arrays.copyOf(messageBytes, messageBytes.length);

		try {
			return objectMapper.readValue(messageBytesCopy, ControlComponentKeyGenerationRequestPayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Unable to deserialize Control Component Key Generation Request Payload", e);
		}

	}

	public byte[] serializeResponse(final ControlComponentPublicKeysPayload controlComponentPublicKeysPayload) {
		checkNotNull(controlComponentPublicKeysPayload);
		try {
			return objectMapper.writeValueAsBytes(controlComponentPublicKeysPayload);
		} catch (final IOException e) {
			throw new UncheckedIOException("Unable to deserialize Control Component Public Keys Payload", e);
		}

	}

	public boolean validateSignature(final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);

		// The controlComponentKeyGenerationRequestPayload does not contain any signature to be validated.
		return true;
	}

	private CryptoPrimitivesSignature generateResponsePayloadSignature(final ControlComponentPublicKeysPayload payload) {
		final String electionEventId = payload.getElectionEventId();

		final Hashable additionalContextData = ChannelSecurityContextData.controlComponentPublicKeys(nodeId, electionEventId);

		try {
			final byte[] signature = signatureKeystoreService.generateSignature(payload, additionalContextData);

			return new CryptoPrimitivesSignature(signature);
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not generate control component public keys payload signature. [contextIds: %s, nodeId: %s]", electionEventId,
							nodeId));
		}
	}

}
