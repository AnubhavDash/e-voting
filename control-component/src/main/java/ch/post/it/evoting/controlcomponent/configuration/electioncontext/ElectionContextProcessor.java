/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.configuration.electioncontext;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SignatureException;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponent.ElectionContextService;
import ch.post.it.evoting.controlcomponent.ElectionEventState;
import ch.post.it.evoting.controlcomponent.ElectionEventStateService;
import ch.post.it.evoting.controlcomponent.VerificationCardService;
import ch.post.it.evoting.controlcomponent.VerificationCardSetService;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.configuration.ElectionContextResponsePayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.election.VerificationCardSetContext;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

/**
 * Consumes the messages asking for the Election Event Context.
 */
@Service
public class ElectionContextProcessor {

	public static final Logger LOGGER = LoggerFactory.getLogger(ElectionContextProcessor.class);

	private final ObjectMapper objectMapper;
	private final ElectionContextService electionContextService;
	private final VerificationCardService verificationCardService;
	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final ElectionEventStateService electionEventStateService;
	private final VerificationCardSetService verificationCardSetService;

	@Value("${nodeID}")
	private int nodeId;

	public ElectionContextProcessor(
			final ObjectMapper objectMapper,
			final ElectionContextService electionContextService,
			final VerificationCardService verificationCardService,
			final SignatureKeystore<Alias> signatureKeystoreService,
			final ElectionEventStateService electionEventStateService,
			final VerificationCardSetService verificationCardSetService) {
		this.objectMapper = objectMapper;
		this.electionContextService = electionContextService;
		this.verificationCardService = verificationCardService;
		this.signatureKeystoreService = signatureKeystoreService;
		this.electionEventStateService = electionEventStateService;
		this.verificationCardSetService = verificationCardSetService;
	}

	public boolean verifyPayloadSignature(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);
		final String electionEventId = electionEventContextPayload.getElectionEventContext().electionEventId();

		final CryptoPrimitivesSignature signature = electionEventContextPayload.getSignature();

		checkState(signature != null, "The signature of the election event context payload is null. [electionEventId: %s, nodeId: %s]",
				electionEventId, nodeId);

		final Hashable additionalContextData = ChannelSecurityContextData.electionEventContext(electionEventId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, electionEventContextPayload, additionalContextData,
					signature.signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format("Could not verify the signature of the election event context payload. [electionEventId: %s, nodeId: %s]",
							electionEventId, nodeId));
		}

		return isSignatureValid;
	}

	private void verifyElectionEventContext(final ElectionEventContext electionEventContext) {
		final String electionEventId = electionEventContext.electionEventId();
		final List<VerificationCardSetContext> verificationCardSetContexts = electionEventContext.verificationCardSetContexts();

		// The foreign key relation in the database ensures every verificationCardSetId in BALLOT_BOX has a matching entry in VERIFICATION_CARD_SET.
		// Checking the number of verificationCardSetIds is needed.
		final int numberOfVerificationCardSetIds = verificationCardSetContexts.size();
		final int savedNumberOfVerificationCardSetIds = verificationCardSetService.numberOfVotingCardSets(electionEventId);
		checkArgument(numberOfVerificationCardSetIds == savedNumberOfVerificationCardSetIds,
				"The number of verification card set IDs should be equal to the one saved for the given election event ID. "
						+ "[electionEventId: %s, nodeId: %s, numberOfVerificationCardSetIds: %s savedNumberOfVerificationCardSetIds: %s]",
				electionEventId, nodeId, numberOfVerificationCardSetIds, savedNumberOfVerificationCardSetIds);

		verificationCardSetContexts.forEach(context -> {
			final String verificationCardSetId = context.verificationCardSetId();
			final int numberOfVerificationCardIds = context.numberOfVotingCards();
			final int savedNumberOfVerificationCardIds = verificationCardService.numberOfVotingCards(electionEventId, verificationCardSetId);
			checkArgument(numberOfVerificationCardIds == savedNumberOfVerificationCardIds,
					"The number of verification card IDs should be equal to the one saved for the given election event and verification card set ID. "
							+ "[electionEventId: %s, nodeId: %s, verificationCardSetId: %s, numberOfVerificationCardIds: %s, savedNumberOfVerificationCardIds: %s]",
					electionEventId, nodeId, verificationCardSetId, numberOfVerificationCardIds, savedNumberOfVerificationCardIds);
		});

		checkArgument(electionEventContext.finishTime().isAfter(LocalDateTime.now()),
				"The election event period should not be finished yet. [electionEventId: %s, nodeId: %s]", electionEventId, nodeId);
	}

	public ElectionContextResponsePayload onRequest(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);
		final ElectionEventContext electionEventContext = electionEventContextPayload.getElectionEventContext();

		verifyElectionEventContext(electionEventContext);

		final String electionEventId = electionEventContext.electionEventId();

		// Validate election event state.
		final ElectionEventState expectedState = ElectionEventState.INITIAL;
		final ElectionEventState electionEventState = electionEventStateService.getElectionEventState(electionEventId);
		checkState(expectedState.equals(electionEventState),
				"The election event is not in the expected state. [electionEventId: %s, nodeId: %s, expected: %s, actual: %s]", electionEventId,
				nodeId, expectedState, electionEventState);

		electionContextService.save(electionEventContext);

		LOGGER.info("Saved election event context. [electionEventId: {}, nodeId: {}]", electionEventId, nodeId);

		return new ElectionContextResponsePayload(nodeId, electionEventId);
	}

	public String getContextId(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);
		return electionEventContextPayload.getElectionEventContext().electionEventId();
	}

	public ElectionEventContextPayload deserializeRequest(final byte[] bytes) {
		checkNotNull(bytes);
		try {
			return objectMapper.readValue(bytes, ElectionEventContextPayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public byte[] serializeResponse(final ElectionContextResponsePayload electionContextResponsePayload) {
		checkNotNull(electionContextResponsePayload);
		try {
			return objectMapper.writeValueAsBytes(electionContextResponsePayload);
		} catch (final JsonProcessingException e) {
			throw new UncheckedIOException(
					String.format("Could not serialize election event context response payload. [electionEventId: %s, nodeId: %s]", electionContextResponsePayload.electionEventId(),
							nodeId), e);
		}
	}
}
