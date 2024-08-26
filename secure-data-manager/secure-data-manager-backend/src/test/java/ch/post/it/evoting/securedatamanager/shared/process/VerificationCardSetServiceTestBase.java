/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.process;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.StringReader;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;

import jakarta.json.Json;
import jakarta.json.JsonReader;

public abstract class VerificationCardSetServiceTestBase {

	protected static final String BALLOT_BOX_ID = "4b88e5ec5fc14e14934c2ef491fe2de7";
	protected static final String VERIFICATION_CARD_SET_ID = "74A4E530B24F4086B099D153321CF1B3";

	protected static Path getPathOfFileInResources(final Path path) throws URISyntaxException {
		return Paths.get(VerificationCardSetServiceTestBase.class.getClassLoader().getResource(path.toString()).toURI());
	}

	protected String getVerificationCardSetWithStatus(final String status) {
		return """
				{
				  "id": "%s",
				  "defaultTitle": "Default Verification Card Set Title",
				  "defaultDescription": "Default Verification Card Set Description",
				  "alias": "Default VCS Alias",
				  "numberOfVotingCardsToGenerate": 10,
				  "electionEvent": {
				    "id": "8324e5f17dc9475d891af3051a22e759"
				  },
				  "ballotBox": {
				    "id": "%s"
				  },
				  "status": "%s"
				}
				""".formatted(VERIFICATION_CARD_SET_ID, BALLOT_BOX_ID, status);
	}

	/**
	 * For the verification card set that is returned by the mock repository, specify its status by setting up the repository with a mock of a
	 * verification card set's JSON.
	 *
	 * @param status the status
	 */
	protected void setStatusForVerificationCardSetFromRepository(final String status,
			final VerificationCardSetRepository verificationCardSetRepositoryMock) throws ResourceNotFoundException {
		try (final JsonReader jsonReader = Json.createReader(new StringReader(getVerificationCardSetWithStatus(status)))) {
			when(verificationCardSetRepositoryMock.getVerificationCardSetJson(any(), any())).thenReturn(jsonReader.readObject());
		}
	}

}
