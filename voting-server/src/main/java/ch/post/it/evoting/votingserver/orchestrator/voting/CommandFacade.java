/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.voting;

import static ch.post.it.evoting.evotinglibraries.domain.ControlComponentConstants.NODE_IDS;
import static com.google.common.base.Preconditions.checkState;

import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.commandmessaging.Command;
import ch.post.it.evoting.commandmessaging.CommandId;
import ch.post.it.evoting.commandmessaging.CommandService;
import ch.post.it.evoting.commandmessaging.Context;

/**
 * Provides reusability and transactionality for command service.
 */
@Service
public class CommandFacade {

	private static final Logger LOGGER = LoggerFactory.getLogger(CommandFacade.class);

	private final CommandService commandService;

	public CommandFacade(final CommandService commandService) {
		this.commandService = commandService;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void saveRequest(final byte[] payload, final String correlationId, final String contextId, final Context context,
			final int nodeId) {

		final CommandId commandId = CommandId.builder()
				.contextId(contextId)
				.context(context.toString())
				.correlationId(correlationId)
				.nodeId(nodeId)
				.build();
		commandService.saveRequest(commandId, payload);
		LOGGER.info("Saved request [commandId: {}]", commandId);
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void saveResponse(final byte[] encodedResponse, final String correlationId, final String contextId, final Context context,
			final int nodeId) {

		final CommandId commandId = CommandId.builder()
				.contextId(contextId)
				.context(context.toString())
				.correlationId(correlationId)
				.nodeId(nodeId)
				.build();

		final List<Command> identicalCommand = commandService.findSemanticallyIdenticalCommand(commandId);
		checkState(identicalCommand.size() <= 1, "Multiple semantically identical commands exist. [commandId: {}]", commandId);

		if (identicalCommand.size() == 1) {
			final byte[] responsePayload = identicalCommand.get(0).getResponsePayload();

			// First time receiving a corresponding response, save it.
			if (responsePayload == null) {
				commandService.saveResponse(commandId, encodedResponse);
				LOGGER.info("Saved response. [commandId: {}]", commandId);
				return;
			}

			// Otherwise check if response is duplicated or not. In both cases, discard response.
			if (Arrays.equals(encodedResponse, responsePayload)) {
				LOGGER.warn("Received duplicated response, doing nothing. [commandId: {}]", commandId);
			} else {
				LOGGER.error("New response does not match previous response. [commandId: {}]", commandId);
			}
		} else {
			LOGGER.warn("No request corresponding to this response found, doing nothing. [commandId: {}]", commandId);
		}

	}

	/**
	 * Get all node responses.
	 *
	 * @param correlationId the id for which to search for the responses.
	 * @return the list of commands-
	 * @throws IllegalStateException if the number of commands found is not the expected.
	 */
	@Transactional(isolation = Isolation.SERIALIZABLE)
	public List<Command> getAllNodesResponses(String correlationId) {
		final List<Command> allMessagesWithCorrelationId = commandService.findAllCommandsWithResponsePayload(correlationId);
		if (allMessagesWithCorrelationId.size() != NODE_IDS.size()) {
			throw new IllegalStateException(String.format("The number of node response is invalid. [expected: %s, actual: %s]",
					NODE_IDS.size(), allMessagesWithCorrelationId.size()));
		}
		return allMessagesWithCorrelationId;
	}
}
