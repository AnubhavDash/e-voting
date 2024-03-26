/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally.process.decrypt;

import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowStep.DECRYPT;
import static ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowStep.DECRYPT_BALLOT_BOX;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.google.common.base.Preconditions;

import ch.post.it.evoting.evotinglibraries.domain.election.BallotBox;
import ch.post.it.evoting.evotinglibraries.domain.validations.Validations;
import ch.post.it.evoting.securedatamanager.shared.process.BallotBoxService;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowExceptionCode;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowExceptionHandler;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowService;
import ch.post.it.evoting.securedatamanager.tally.process.VerifyElectoralBoardPasswordService;

@Service
@ConditionalOnProperty("role.isTally")
public class DecryptService {
	private static final Logger LOGGER = LoggerFactory.getLogger(DecryptService.class);
	private final ExecutorService executorService;
	private final WorkflowService workflowService;
	private final BallotBoxService ballotBoxService;
	private final MixOfflineFacade mixOfflineFacade;
	private final WorkflowExceptionHandler workflowExceptionHandler;
	private final VerifyElectoralBoardPasswordService verifyElectoralBoardPasswordService;

	public DecryptService(
			final ExecutorService executorService,
			final WorkflowService workflowService,
			final BallotBoxService ballotBoxService,
			final MixOfflineFacade mixOfflineFacade,
			final WorkflowExceptionHandler workflowExceptionHandler,
			final VerifyElectoralBoardPasswordService verifyElectoralBoardPasswordService) {
		this.executorService = executorService;
		this.workflowService = workflowService;
		this.ballotBoxService = ballotBoxService;
		this.mixOfflineFacade = mixOfflineFacade;
		this.workflowExceptionHandler = workflowExceptionHandler;
		this.verifyElectoralBoardPasswordService = verifyElectoralBoardPasswordService;
	}

	public void decrypt(final String electionEventId, final List<String> ballotBoxIds, final List<char[]> electoralBoardPasswords) {
		validateUUID(electionEventId);
		final List<String> ballotBoxIdsCopy = ballotBoxIds.stream().map(Validations::validateUUID).toList();

		LOGGER.info("Decrypting ballot boxes... [electionEventId: {}]", electionEventId);

		// Passwords validation
		checkNotNull(electoralBoardPasswords);
		electoralBoardPasswords.forEach(Preconditions::checkNotNull);
		IntStream.range(0, electoralBoardPasswords.size()).parallel()
				.forEach(memberIndex -> checkArgument(
						verifyElectoralBoardPasswordService.verifyElectoralBoardMemberPassword(electionEventId, memberIndex,
								electoralBoardPasswords.get(memberIndex))));

		workflowService.notifyInProgress(DECRYPT);

		final List<CompletableFuture<Void>> futures = ballotBoxIdsCopy.stream()
				.map(ballotBoxId -> (Runnable) () -> {
					workflowService.notifyInProgress(DECRYPT_BALLOT_BOX, ballotBoxId);

					// Copy the passwords. This copy will be wiped later by the process.
					final List<char[]> passwords = electoralBoardPasswords.stream().map(char[]::clone).toList();
					checkArgument(passwords.size() >= 2);

					try {
						mixOfflineFacade.mixOffline(electionEventId, ballotBoxId, passwords);
					} catch (final CheckedIllegalStateException e) {
						workflowService.notifyError(DECRYPT_BALLOT_BOX, ballotBoxId, WorkflowExceptionCode.DEFAULT);
						final String errorMessage = String.format("The final mixing and decryption of the ballot box failed. [electionEventId: %s, ballotBoxId: %s",
								electionEventId,
								ballotBoxId);
						throw new IllegalStateException(errorMessage, e);
					}
					workflowService.notifyComplete(DECRYPT_BALLOT_BOX, ballotBoxId);

				})
				.map(task -> CompletableFuture.runAsync(task, executorService))
				.toList();

		CompletableFuture.allOf(futures.toArray(new CompletableFuture[] {}))
				.thenRun(() -> {
					// Wipe the passwords after usage.
					electoralBoardPasswords.forEach(pw -> Arrays.fill(pw, '0'));
					LOGGER.info("All requested ballot boxes have been mixed and downloaded. [electionEventId: {}]", electionEventId);
				})
				.exceptionally(throwable -> {
					// Wipe the passwords after usage.
					electoralBoardPasswords.forEach(pw -> Arrays.fill(pw, '0'));
					final WorkflowExceptionCode exceptionCode = workflowExceptionHandler.handleException(DECRYPT, throwable);
					workflowService.notifyError(DECRYPT, exceptionCode);
					LOGGER.error("Some ballot box mix or download failed. [electionEventId: {}}]", electionEventId, throwable);
					return null;
				});
	}

	public List<BallotBox> getBallotBoxes(final String electionEventId) {
		return ballotBoxService.getBallotBoxes(electionEventId);
	}
}
