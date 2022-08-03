/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.api.tally;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import javax.xml.bind.JAXBException;
import javax.xml.stream.XMLStreamException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.xml.sax.SAXException;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.exceptions.FailedValidationException;
import ch.post.it.evoting.securedatamanager.commons.PathResolver;
import ch.post.it.evoting.securedatamanager.integration.plugin.ExecutionListener;
import ch.post.it.evoting.securedatamanager.integration.plugin.ResultCode;
import ch.post.it.evoting.securedatamanager.integration.plugin.SequentialExecutor;
import ch.post.it.evoting.securedatamanager.services.application.service.ElectionEventService;
import ch.post.it.evoting.securedatamanager.services.domain.model.operation.OperationResult;
import ch.post.it.evoting.securedatamanager.services.domain.model.operation.OperationsData;
import ch.post.it.evoting.securedatamanager.services.domain.model.operation.OperationsOutputCode;

@ExtendWith(MockitoExtension.class)
class OperationsTallyControllerTest {

	private static final String ERROR = "Error";
	private static final String DOWNLOADED = "downloaded";
	private static final String ELECTION_EVENT_ALIAS = "eeAlias";
	private static final String BALLOT_BOX_STATUS = "DOWNLOADED";
	private static final String RSA_PRIVATE_KEY = """
			-----BEGIN RSA PRIVATE KEY-----
			MIIEvAIBADANBgkqhkiG9w0BAQEFAASCBKYwggSiAgEAAoIBAQCyO0YiTxLEP44S
			IGk/b9MlQAXS6nC4oYyTrAfxHCi/zxW/MmtWbY0K2JxOTkVSD5QbmvwkCutXi0k9
			EdDK+orAXg2KSy686O/cfIh/iho6FmNPyEOd7UF+/5wWpknrUaTQyMA2H9Pmr2/E
			RH/tN1Q0cqmhFX41WUo3lsRT81DkVCNVeJx+zDGHpjp+XY8gWpPYJ+MP4WQE9TWJ
			P2rIlgcDfwhG/A21yK0WAJ5nB0Y+jGI8+HVYdjxXGlRUG//YmxS2sH+sAhsapmjE
			Aha+KMk972jVNjdWU7OT0BJnUB5q286Kv6INUnk6kqYufNzjpCAY9SyMjKjpKN71
			3Gka2gZBAgMBAAECggEAFlPam12wiik0EQ1CYhIOL3JvyFZaPKbwR2ebrxbJ/A1j
			OgqE69TZgGxWWHDxui/9a9/kildb2CG40Q+0SllMnICrzZFRj5TWx5ZKOz//vRsk
			4c/CuLwKInC/Cw9V30bhEM61VZJzJ0j/BWVXaU4vHEro+ScKIoDHDWOzwJiQn6m9
			C+Ti5lFpax3hx8ZrgPqmBCFYNvErrWkOr7mCYl0jS+E22c68yn8+LjdlF1LWUa6N
			zutk3MPj5UwEyR0h7EZReCeGkPTMQNyOBhDcmAtlEno4fjtZzUDHRjh8/QpG1Mz/
			alavvrkjswc1DmRUOdgiYu+Waxan5noBhxEAvd/hyQKBgQDjYJD0n+m0tUrpNtX0
			+mdzHstClHrpx5oNxs4sIBjCoCwEXaSpeY8+JxCdnZ6n29mLZLq/wPXxZ3EJcOSZ
			PYUvZJfV/IUvoLPFbtT3ILzDTcAAeHj2GAOpzYP8J1JSFsc78ZjKMF1XeNjXcq8T
			XNXoWfY7N/fShoycVeG42JJCFwKBgQDIqvHL0QfJ8r6yM8Efj7Zq6Wa4C9okORes
			8UVWfBoO6UOWvpK+D9IjnaEisJcnEalwNi8/eKudR9hfvmzATV+t3YJIgktto3TT
			BWLsEyniNU4vSTl7GPBrV2xabWogbChlt7TXUfw6YogaBKm43snYXBbJFc+NcpQH
			ONB5igppZwKBgGDyYHvc3wGsttb/CXTde1RLUfD+a/XXpCixlmCcAtKhBoOKBdY4
			vUmL0HrTpLz/cR8NAM8XkAWwzDJxTxbDc1EEu/SCKatoAp5wph8Ed1dyhCXvN+v9
			yzoQJXFStrfHfIVjenji7DmKjjI2dM11rMLX8LPJJkI+Gh/iQk7VEG9bAoGAH/aS
			sztleTZwR6RUw7k5fkgVM4W3xoNNkR+RQthbsjpXqMBMUXflqgSmsQbd3LxEd/o5
			hmurMk9KWN3VJsBsWB5rbS9L4nfh2OcHvcDDsCN7g66vODtduEthl/nLqMRxnton
			NRD7EzW0pihN/IOINS1d98PAnrA8gfX7xxBE3ksCgYBvoljHGjvy3bPJ++vDGKJK
			y6JuEeRVzgdPXEb60uU+BR7kdh+MMsZLmgfFTgza3R+/xeZcC/cuOPsbzeooRQi/
			9NpKwSCXjVNk9nglUWBoPRh4uYqrArWn+HoR7MI/BxeRJm5e1+ii8P19Y9joX5s0
			Q3OLn8GeH56ClJmNiWDhsA==
			-----END RSA PRIVATE KEY-----""";
	private static final String INVALID_ELECTION_EVENT_ID = "invalid-ee-id";
	private static final String ELECTION_EVENT_ID = "a9d805a0d9ef4deeb4b14838f7e8ed8a";

	private final List<String> result = Collections.singletonList("command");

	@Mock
	private Path pathMock;
	@Mock
	private PathResolver pathResolver;
	@Mock
	private SequentialExecutor sequentialExecutor;
	@Mock
	private ElectionEventService electionEventService;
	@Spy
	@InjectMocks
	private OperationsTallyController operationsController;

	@Test
	void generatePostVotingOutputsOperationPrivateKeyInBase64Missing() {
		final OperationsData requestBody = new OperationsData();

		final NullPointerException exception = assertThrows(NullPointerException.class,
				() -> operationsController.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, BALLOT_BOX_STATUS, requestBody));

		assertNull(exception.getMessage());
	}

	@Test
	void generatePostVotingOutputsOperationPrivateKeyNotInBase64() {
		final OperationsData requestBody = new OperationsData();
		final String invalidBase64Char = "#";
		final String pem = RSA_PRIVATE_KEY.replace("MIIE", "MI" + invalidBase64Char + "E"); // # is NOT a base64 char
		requestBody.setPrivateKeyInBase64(pem);

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> operationsController.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, BALLOT_BOX_STATUS, requestBody));

		final String expectedMessage = String.format("The given PEM content is not a valid Base64 encoded. [string: %s]", pem);
		assertEquals(expectedMessage, exception.getMessage());
	}

	@Test
	void generatePostVotingOutputsOperationPrivateKeyInBase64Empty() {
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64("");

		final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
				() -> operationsController.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, BALLOT_BOX_STATUS, requestBody));
		assertEquals("Certificate PEM parameter is required.", exception.getMessage());
	}

	@Test
	void generatePostVotingOutputsOperationErrorStatusNameNoEnumConstant() {
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64(RSA_PRIVATE_KEY);

		when(electionEventService.getElectionEventAlias(ELECTION_EVENT_ID)).thenReturn(ELECTION_EVENT_ALIAS);

		final ResponseEntity<OperationResult> postVotingOutputs = operationsController
				.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, BALLOT_BOX_STATUS, requestBody);

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, postVotingOutputs.getStatusCode());
		assertEquals(OperationsOutputCode.ERROR_STATUS_NAME.value(), postVotingOutputs.getBody().getError());
	}

	@Test
	void generatePostVotingOutputsOperationStatusNameErrorPhaseNameNull() {
		final String ballotBoxStatus = "READY";
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64(RSA_PRIVATE_KEY);

		final ResponseEntity<OperationResult> postVotingOutputs = operationsController
				.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, ballotBoxStatus, requestBody);

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, postVotingOutputs.getStatusCode());
		assertEquals(OperationsOutputCode.ERROR_STATUS_NAME.value(), postVotingOutputs.getBody().getError());
	}

	@Test
	void generatePostVotingOutputsOperationWhenCallbackError() throws XMLStreamException, JAXBException, IOException, SAXException {
		doReturn(result).when(operationsController).getCommands(any());
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64(RSA_PRIVATE_KEY);

		when(electionEventService.getElectionEventAlias(ELECTION_EVENT_ID)).thenReturn(ELECTION_EVENT_ALIAS);
		when(pathResolver.resolve(anyString())).thenReturn(pathMock);

		doAnswer((Answer<ExecutionListener>) invocation -> {
			final Object[] args = invocation.getArguments();
			final ExecutionListener callback = (ExecutionListener) args[2];
			callback.onError(ResultCode.GENERAL_ERROR.value());
			callback.onMessage(ERROR);
			return null;
		}).when(sequentialExecutor).execute(any(), any(), any(ExecutionListener.class));

		final ResponseEntity<OperationResult> postVotingOutputs = operationsController
				.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, DOWNLOADED, requestBody);

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, postVotingOutputs.getStatusCode());
		assertEquals(ResultCode.GENERAL_ERROR.value(), postVotingOutputs.getBody().getError());
	}

	@Test
	void generatePostVotingOutputsOperationHappyPath() throws XMLStreamException, JAXBException, IOException, SAXException {
		doReturn(result).when(operationsController).getCommands(any());
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64(RSA_PRIVATE_KEY);

		when(electionEventService.getElectionEventAlias(ELECTION_EVENT_ID)).thenReturn(ELECTION_EVENT_ALIAS);
		when(pathResolver.resolve(anyString())).thenReturn(pathMock);

		final ResponseEntity<OperationResult> postVotingOutputs = operationsController
				.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, DOWNLOADED, requestBody);

		assertEquals(HttpStatus.OK, postVotingOutputs.getStatusCode());
		assertNull(postVotingOutputs.getBody());
	}

	@Test
	void generatePostVotingOutputsOperationInvalidEEId() {
		final OperationsData requestBody = new OperationsData();
		requestBody.setPrivateKeyInBase64(RSA_PRIVATE_KEY);

		final ResponseEntity<OperationResult> postVotingOutputs = operationsController
				.generatePostVotingOutputsOperation(ELECTION_EVENT_ID, DOWNLOADED, requestBody);

		assertEquals(HttpStatus.NOT_FOUND, postVotingOutputs.getStatusCode());
		assertEquals(OperationsOutputCode.MISSING_PARAMETER.value(), postVotingOutputs.getBody().getError());
	}

	@Test
	void generatePostVotingOutputsOperationWrongElectionEventId() {
		final OperationsData operationsData = new OperationsData();
		assertThrows(FailedValidationException.class,
				() -> operationsController.generatePostVotingOutputsOperation(INVALID_ELECTION_EVENT_ID, BALLOT_BOX_STATUS, operationsData));
	}

}
