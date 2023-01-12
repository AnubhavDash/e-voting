/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.domain.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import ch.post.it.evoting.domain.SecurityLevelTestingOnly;
import ch.post.it.evoting.securedatamanager.services.domain.model.generator.DataGeneratorResponse;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.ballotbox.BallotBoxRepository;

@SecurityLevelTestingOnly
@ExtendWith(MockitoExtension.class)
class BallotBoxDataGeneratorServiceImplTest {

	@InjectMocks
	@Spy
	private BallotBoxDataGeneratorService ballotBoxDataGeneratorService;
	@Mock
	private BallotBoxRepository ballotBoxRepositoryMock;

	@Test
	void generateWithIdNull() {
		final DataGeneratorResponse result = ballotBoxDataGeneratorService.generate(null, null);
		assertFalse(result.isSuccessful());
	}

	@Test
	void generateWithIdEmpty() {
		final DataGeneratorResponse result = ballotBoxDataGeneratorService.generate("", null);
		assertFalse(result.isSuccessful());
	}

	@Test
	void generateWithIdNotFound() {
		final String ballotBoxId = "123456";

		when(ballotBoxRepositoryMock.find(ballotBoxId)).thenReturn(JsonConstants.EMPTY_OBJECT);

		final DataGeneratorResponse result = ballotBoxDataGeneratorService.generate(ballotBoxId, null);
		assertFalse(result.isSuccessful());
	}

	@Test
	void generateWithValidId() {
		final String ballotBoxId = "1234aa1d3f194c11aac03e421472b6bb";
		final String electionEventId = "1234aa1d3f194c11aac03e421444b6bb";

		final DataGeneratorResponse response = new DataGeneratorResponse();
		doReturn(response).when(ballotBoxDataGeneratorService).generate(ballotBoxId, electionEventId);

		final DataGeneratorResponse result = ballotBoxDataGeneratorService.generate(ballotBoxId, electionEventId);
		assertTrue(result.isSuccessful());
	}

}
