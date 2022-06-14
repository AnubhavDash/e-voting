package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.ControlComponentConstants.NODE_IDS;
import static ch.post.it.evoting.cryptoprimitives.utils.Validations.allEqual;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.domain.tally.ConfirmedEncryptedVotesPayload;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
class ConfirmedEncryptedVotesPayloadFileRepository {

	private static final String FILE_PREFIX = "confirmedEncryptedVotesPayload_";

	private final ObjectMapper objectMapper;
	private final PathResolver payloadResolver;

	ConfirmedEncryptedVotesPayloadFileRepository(final ObjectMapper objectMapper, final PathResolver payloadResolver) {
		this.objectMapper = objectMapper;
		this.payloadResolver = payloadResolver;
	}

	/**
	 * Saves the control component ballot box payload to the filesystem for the given election event, ballot, ballot box, control component
	 * combination.
	 *
	 * @return the path of the saved file.
	 * @throws NullPointerException     if any of the inputs is null.
	 * @throws IllegalArgumentException if any of the inputs is not valid.
	 * @see PathResolver to get the resolved file Path.
	 */
	List<Path> saveAll(final String ballotId, final List<ConfirmedEncryptedVotesPayload> confirmedEncryptedVotesPayloads) {
		checkNotNull(confirmedEncryptedVotesPayloads);

		final int numberOfPayloads = confirmedEncryptedVotesPayloads.size();
		final int expectedNumberOfPayloads = NODE_IDS.size();
		checkArgument(numberOfPayloads == expectedNumberOfPayloads, "Wrong number of payload to save. [actual: %s, expected: %s]", numberOfPayloads,
				expectedNumberOfPayloads);

		checkArgument(allEqual(confirmedEncryptedVotesPayloads.stream(), ConfirmedEncryptedVotesPayload::getEncryptionGroup),
				"All payloads must have the same encryption group.");
		checkArgument(allEqual(confirmedEncryptedVotesPayloads.stream(), ConfirmedEncryptedVotesPayload::getElectionEventId),
				"All payloads must have the same election event id.");
		checkArgument(allEqual(confirmedEncryptedVotesPayloads.stream(), ConfirmedEncryptedVotesPayload::getBallotBoxId),
				"All payloads must have the same ballot box id.");

		return confirmedEncryptedVotesPayloads.stream()
				.map(confirmedEncryptedVotesPayload -> {
					final String electionEventId = confirmedEncryptedVotesPayload.getElectionEventId();
					final String ballotBoxId = confirmedEncryptedVotesPayload.getBallotBoxId();
					final int nodeId = confirmedEncryptedVotesPayload.getNodeId();

					final Path payloadPath = payloadPath(electionEventId, ballotId, ballotBoxId, nodeId);

					try {
						final Path filePath = Files.createFile(payloadPath);
						objectMapper.writeValue(filePath.toFile(), confirmedEncryptedVotesPayload);
						return filePath;
					} catch (final IOException e) {
						throw new UncheckedIOException("Failed to write payload to file system.", e);
					}
				})
				.toList();
	}

	private Path payloadPath(final String electionEventId, final String ballotId, final String ballotBoxId, final int nodeId) {
		final Path ballotBoxPath = payloadResolver.resolveBallotBoxPath(electionEventId, ballotId, ballotBoxId);
		return ballotBoxPath.resolve(FILE_PREFIX + nodeId + Constants.JSON);
	}
}
