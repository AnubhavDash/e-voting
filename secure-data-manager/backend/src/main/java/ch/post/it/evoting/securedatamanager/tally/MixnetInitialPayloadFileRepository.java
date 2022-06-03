/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetInitialPayload;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

@Repository
public class MixnetInitialPayloadFileRepository extends MixnetPayloadFileRepository {

	@Autowired
	public MixnetInitialPayloadFileRepository(
			@Value("${shufflePayload.filePrefix:mixnetInitialPayload_}")
			final String filePrefix, final ObjectMapper objectMapper, final PathResolver payloadResolver) {
		super(filePrefix, objectMapper, payloadResolver);
	}

	/**
	 * Gets the mixnet initial payload stored on the filesystem for the given election event, ballot and ballot box combination.
	 *
	 * @return the MixnetInitialPayload object read from the stored file.
	 * @throws NullPointerException     if any of the inputs is null.
	 * @throws IllegalArgumentException if any of the inputs is not valid.
	 * @see PathResolver to get the resolved file Path.
	 */
	public MixnetInitialPayload getPayload(final String electionEventId, final String ballotId, final String ballotBoxId) {
		validateUUID(electionEventId);
		validateUUID(ballotId);
		validateUUID(ballotBoxId);

		final Path payloadPath = payloadPath(electionEventId, ballotId, ballotBoxId, 0);

		try {
			return objectMapper.readValue(payloadPath.toFile(), MixnetInitialPayload.class);
		} catch (final IOException e) {
			throw new UncheckedIOException(
					String.format("Unable to read the mixnet initial payload file [electionEventId: %s, ballotId: %s, ballotBoxId: %s]",
							electionEventId, ballotId, ballotBoxId), e);
		}
	}

	/**
	 * Saves the mix net initial payload to the filesystem for the given election event, ballot and ballot box.
	 *
	 * @return the path of the saved file.
	 * @throws NullPointerException     if any of the inputs is null.
	 * @throws IllegalArgumentException if any of the inputs is not valid.
	 * @see PathResolver to get the resolved file Path.
	 */
	public Path savePayload(final String electionEventId, final String ballotId, final String ballotBoxId, final MixnetInitialPayload payload) {
		return super.savePayload(electionEventId, ballotId, ballotBoxId, payload, 0);
	}
}
