/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.sdmonline.configuration.setupvoting;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.RetryContext;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.domain.configuration.setupvoting.ComputingStatus;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.ControlComponentCodeSharesPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;
import ch.post.it.evoting.securedatamanager.sdmcommon.JsonConstants;
import ch.post.it.evoting.securedatamanager.sdmcommon.JsonUtils;
import ch.post.it.evoting.securedatamanager.sdmcommon.SetupComponentVerificationDataPayloadFileRepository;
import ch.post.it.evoting.securedatamanager.sdmcommon.VotingCardSetRepository;
import ch.post.it.evoting.securedatamanager.sdmcommon.infrastructure.WebClientFactory;

import reactor.core.publisher.Mono;

@Service
public class EncryptedLongReturnCodeSharesService {

	private static final String VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE = "The voting-portal connection is not enabled.";
	private static final Logger LOGGER = LoggerFactory.getLogger(EncryptedLongReturnCodeSharesService.class);
	private final VotingCardSetRepository votingCardSetRepository;
	private final SetupComponentVerificationDataPayloadFileRepository setupComponentVerificationDataPayloadFileRepository;
	private final RetryableRemoteCall retryableRemoteCall;
	private final boolean isVotingPortalEnabled;
	private final WebClientFactory webClientFactory;

	public EncryptedLongReturnCodeSharesService(
			final VotingCardSetRepository votingCardSetRepository,
			final SetupComponentVerificationDataPayloadFileRepository setupComponentVerificationDataPayloadFileRepository,
			final RetryableRemoteCall retryableRemoteCall,
			@Value("${voting.portal.enabled}")
			final boolean isVotingPortalEnabled, final WebClientFactory webClientFactory) {
		this.votingCardSetRepository = votingCardSetRepository;
		this.setupComponentVerificationDataPayloadFileRepository = setupComponentVerificationDataPayloadFileRepository;
		this.retryableRemoteCall = retryableRemoteCall;
		this.isVotingPortalEnabled = isVotingPortalEnabled;
		this.webClientFactory = webClientFactory;
	}

	/**
	 * Send the Setup Component verification data to the control components to generate the encrypted long Return Code Shares (encrypted long Choice
	 * Return Code shares and encrypted long Vote Cast Return Code shares).
	 */
	@Retryable(retryFor = { UncheckedIOException.class,
			IllegalStateException.class }, maxAttemptsExpression = "${compute-gen-enc-long-code-shares.retryable-calls.max-attempts}")
	public void computeGenEncLongCodeShares(final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) {

		checkNotNull(setupComponentVerificationDataPayload);
		checkState(isVotingPortalEnabled, VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE);

		final String electionEventId = setupComponentVerificationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVerificationDataPayload.getVerificationCardSetId();
		final int chunkId = setupComponentVerificationDataPayload.getChunkId();

		final RetryContext retryContext = RetrySynchronizationManager.getContext();
		final int retryNumber = retryContext.getRetryCount();
		if (retryNumber != 0) {
			LOGGER.warn(
					"Retrying of request for compute the encrypted long return code shares. [retryNumber: {}, electionEventId: {}, verificationCardSetId: {}, chunkId: {}]",
					retryNumber, electionEventId, verificationCardSetId, chunkId);
		}

		final ResponseEntity<Void> response = webClientFactory.getWebClient(
						String.format("Compute unsuccessful. [electionEventId: %s, verificationCardSetId: %s, chunkId: %s]",
								electionEventId,
								verificationCardSetId, chunkId))
				.put()
				.uri(uriBuilder -> uriBuilder.path(
								"api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunk/{chunkId}/computegenenclongcodeshares")
						.build(electionEventId, verificationCardSetId, chunkId))
				.accept(MediaType.APPLICATION_JSON)
				.body(Mono.just(setupComponentVerificationDataPayload), SetupComponentVerificationDataPayload.class)
				.retrieve()
				.toBodilessEntity()
				.block();

		checkState(checkNotNull(response).getStatusCode().is2xxSuccessful());
	}

	/**
	 * Check if the control components finished the generation of the encrypted long Return Code Shares and update the status of the voting card set
	 * they belong to. The SDM checks if the number of generated encrypted long Return Code Shares (number of chunks) in the voting server corresponds
	 * to the number of Setup Component verification data (number of chunks) in the SDM.
	 */
	public void updateVotingCardSetsComputationStatus(final String electionEventId) {

		validateUUID(electionEventId);
		checkState(isVotingPortalEnabled, VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE);

		final Map<String, Object> votingCardSetsParams = new HashMap<>();
		votingCardSetsParams.put(JsonConstants.STATUS, ComputingStatus.COMPUTING.name());
		votingCardSetsParams.put(JsonConstants.ELECTION_EVENT_DOT_ID, electionEventId);

		final String votingCardSetJSON = votingCardSetRepository.list(votingCardSetsParams);
		final JsonArray votingCardSets = JsonUtils.getJsonObject(votingCardSetJSON).getJsonArray(JsonConstants.RESULT);

		for (int i = 0; i < votingCardSets.size(); i++) {
			final JsonObject votingCardSetInArray = votingCardSets.getJsonObject(i);
			final String verificationCardSetId = votingCardSetInArray.getString(JsonConstants.VERIFICATION_CARD_SET_ID);

			final int chunkCount = setupComponentVerificationDataPayloadFileRepository.getCount(electionEventId, verificationCardSetId);

			final ComputingStatus computingStatus = webClientFactory.getWebClient(
							String.format("Get status unsuccessful. [electionEventId: %s, verificationCardSetId: %s, chunkCount: %s]",
									electionEventId,
									verificationCardSetId, chunkCount))
					.get()
					.uri(uriBuilder -> uriBuilder.path(
									"api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunkcount/{chunkCount}/status")
							.build(electionEventId, verificationCardSetId, chunkCount))
					.accept(MediaType.APPLICATION_JSON)
					.retrieve()
					.bodyToMono(ComputingStatus.class)
					.block();

			checkNotNull(computingStatus, "Returned status is null. [electionEventId: %s, verificationCardSetId: %s, chunkCount: %s]",
					electionEventId, verificationCardSetId, chunkCount);

			final JsonObjectBuilder builder = Json.createObjectBuilder(votingCardSetInArray);
			builder.add(JsonConstants.STATUS, computingStatus.toString());

			votingCardSetRepository.update(builder.build().toString());
		}
	}

	/**
	 * Download the control components' encrypted long Choice Return codes and the encrypted long Vote Cast Return code shares.
	 */
	public List<ControlComponentCodeSharesPayload> downloadGenEncLongCodeShares(final String electionEventId, final String verificationCardSetId,
			final int chunkId) {

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);
		checkArgument(chunkId >= 0);

		checkState(isVotingPortalEnabled, VOTING_PORTAL_CONNECTION_NOT_ENABLED_MESSAGE);

		final List<ControlComponentCodeSharesPayload> controlComponentCodeSharesPayloads = retryableRemoteCall.downloadGenEncLongCodeShares(
						electionEventId, verificationCardSetId, chunkId).stream()
				.sorted(Comparator.comparingInt(ControlComponentCodeSharesPayload::getNodeId))
				.toList();

		checkState(ControlComponentConstants.NODE_IDS.equals(controlComponentCodeSharesPayloads.stream()
						.parallel()
						.map(controlComponentCodeSharesPayload -> {

							checkState(controlComponentCodeSharesPayload.getElectionEventId().equals(electionEventId),
									"The controlComponentCodeSharesPayload's election event id does not correspond to the election event id of the request");

							checkState(controlComponentCodeSharesPayload.getVerificationCardSetId().equals(verificationCardSetId),
									"The controlComponentCodeSharesPayload's verification card set id does not correspond to the verification card set id of the request");

							checkState(controlComponentCodeSharesPayload.getChunkId() == chunkId,
									"The control component code shares payloads must have the expected chunk id");

							return controlComponentCodeSharesPayload.getNodeId();
						})
						.collect(Collectors.toSet())),
				"There must be exactly the expected number of control component code shares payloads with the expected node ids.");

		return controlComponentCodeSharesPayloads;
	}

	@Service
	static class RetryableRemoteCall {
		private static final Logger LOGGER = LoggerFactory.getLogger(EncryptedLongReturnCodeSharesService.RetryableRemoteCall.class);
		private final WebClientFactory webClientFactory;

		public RetryableRemoteCall(final WebClientFactory webClientFactory) {
			this.webClientFactory = webClientFactory;
		}

		@Retryable(retryFor = { UncheckedIOException.class,
				IOException.class }, maxAttemptsExpression = "${download-genenclongcodeshares.retryable-calls.max-attempts}")
		List<ControlComponentCodeSharesPayload> downloadGenEncLongCodeShares(final String electionEventId, final String verificationCardSetId,
				final int chunkId) {
			validateUUID(electionEventId);
			validateUUID(verificationCardSetId);
			checkArgument(chunkId >= 0);

			final RetryContext retryContext = RetrySynchronizationManager.getContext();
			final int retryNumber = retryContext.getRetryCount();
			if (retryNumber != 0) {
				LOGGER.warn(
						"Retrying of request for downloading the GenEncLongCodeShares. [retryNumber: {}, electionEventId: {}, verificationCardSetId: {}, chunkId: {}]",
						retryNumber, electionEventId, verificationCardSetId, chunkId);
			}

			return webClientFactory.getWebClient(
							String.format("Download unsuccessful. [electionEventId: %s, verificationCardSetId: %s, chunkId: %s]",
									electionEventId, verificationCardSetId, chunkId))
					.get()
					.uri(uriBuilder -> uriBuilder.path(
									"api/v1/configuration/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}/chunk/{chunkId}/download")
							.build(electionEventId, verificationCardSetId, chunkId))
					.accept(MediaType.APPLICATION_JSON)
					.retrieve()
					.bodyToFlux(ControlComponentCodeSharesPayload.class)
					.collectList()
					.block();
		}
	}
}
