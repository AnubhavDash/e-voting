/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.business.configuration;

import static ch.post.it.evoting.controlcomponent.MessageConsumer.MESSAGE_TYPE;
import static ch.post.it.evoting.controlcomponent.TestKeyStoreInitializer.KEYSTORE_FILENAME_PATH;
import static ch.post.it.evoting.controlcomponent.TestKeyStoreInitializer.KEYSTORE_PASSWORD_FILENAME_PATH;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.security.SignatureException;
import java.util.UUID;
import java.util.stream.IntStream;

import jakarta.jms.JMSException;
import jakarta.jms.Message;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponent.ArtemisSupport;
import ch.post.it.evoting.controlcomponent.ElectionSetupUtils;
import ch.post.it.evoting.controlcomponent.TestDatabaseCleanUpService;
import ch.post.it.evoting.controlcomponent.TestSigner;
import ch.post.it.evoting.controlcomponent.domain.ElectionEventEntity;
import ch.post.it.evoting.controlcomponent.domain.VerificationCard;
import ch.post.it.evoting.controlcomponent.domain.VerificationCardSetEntity;
import ch.post.it.evoting.controlcomponent.service.ElectionEventService;
import ch.post.it.evoting.controlcomponent.service.VerificationCardService;
import ch.post.it.evoting.controlcomponent.service.VerificationCardSetService;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

@DisplayName("ElectionContextProcessor consuming")
class ElectionContextProcessorIT extends ArtemisSupport {

	private static final Random RANDOM = RandomFactory.createRandom();

	private ElectionEventContextPayload electionEventContextPayload;
	private byte[] electionContextPayloadBytes;
	private byte[] modifiedElectionContextPayloadBytes;
	private byte[] invalidElectionContextPayloadBytes;

	@Autowired
	private JmsTemplate jmsTemplate;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ElectionEventService electionEventService;

	@Autowired
	private VerificationCardSetService verificationCardSetService;

	@Autowired
	private VerificationCardService verificationCardService;

	@Autowired
	private TestDatabaseCleanUpService testDatabaseCleanUpService;

	@BeforeEach
	void setUp() throws IOException, SignatureException {
		// Request payload.
		final String electionEventId = RANDOM.genRandomString(ID_LENGTH, Base16Alphabet.getInstance());
		final GqGroup encryptionGroup = GroupTestData.getLargeGqGroup();
		final ElectionEventContext electionEventContext = ElectionSetupUtils.genElectionEventContext(electionEventId, encryptionGroup, 1, 10);
		electionEventContextPayload = new ElectionEventContextPayload(encryptionGroup, electionEventContext);

		final TestSigner sdmSigner = new TestSigner(KEYSTORE_FILENAME_PATH, KEYSTORE_PASSWORD_FILENAME_PATH, Alias.SDM_CONFIG);
		sdmSigner.sign(electionEventContextPayload, ChannelSecurityContextData.electionEventContext(electionEventId));

		electionContextPayloadBytes = objectMapper.writeValueAsBytes(electionEventContextPayload);

		saveInDatabase(electionEventContextPayload, false);

		// Modified request payload.
		final ElectionEventContext modifiedElectionEventContext = ElectionSetupUtils.genElectionEventContext(electionEventId, encryptionGroup, 1, 10);
		final ElectionEventContextPayload modifiedElectionEventContextPayload = new ElectionEventContextPayload(encryptionGroup,
				modifiedElectionEventContext);
		sdmSigner.sign(modifiedElectionEventContextPayload, ChannelSecurityContextData.electionEventContext(electionEventId));
		modifiedElectionContextPayloadBytes = objectMapper.writeValueAsBytes(modifiedElectionEventContextPayload);

		// Invalid request payload.
		final String otherElectionEventId = RANDOM.genRandomString(ID_LENGTH, Base16Alphabet.getInstance());
		final ElectionEventContext invalidElectionEventContext = ElectionSetupUtils.genElectionEventContext(otherElectionEventId,
				encryptionGroup, 1, 1);
		final ElectionEventContextPayload invalidElectionEventContextPayload = new ElectionEventContextPayload(encryptionGroup,
				invalidElectionEventContext);

		sdmSigner.sign(invalidElectionEventContextPayload, ChannelSecurityContextData.electionEventContext(otherElectionEventId));

		invalidElectionContextPayloadBytes = objectMapper.writeValueAsBytes(invalidElectionEventContextPayload);

		saveInDatabase(invalidElectionEventContextPayload, true);
	}

	@AfterEach
	void cleanUp() {
		testDatabaseCleanUpService.cleanUp();
	}

	@Test
	@DisplayName("a request for the first time saves ElectionEventContext")
	void firstTimeCommand() throws JMSException {
		// Send to request queue the ElectionContextPayload.
		final String correlationId = UUID.randomUUID().toString();
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, electionContextPayloadBytes, jmsMessage -> {
			jmsMessage.setJMSCorrelationID(correlationId);
			jmsMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jmsMessage;
		});

		// Verifications.
		final Message responseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);
		assertNotNull(responseMessage);
		assertEquals(correlationId, responseMessage.getJMSCorrelationID());
	}

	@Test
	@DisplayName("an identical command sent twice sends previous response")
	void identicalCommandTwice() throws JMSException {
		// Send to request queue the ElectionContextPayload for the first time.
		final String correlationId = UUID.randomUUID().toString();
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, electionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});
		final Message firstResponseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);

		// Send to request queue the ElectionContextPayload for the second time.
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, electionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});
		final Message secondResponseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);

		// Verifications.
		assertNotNull(firstResponseMessage);
		assertNotNull(secondResponseMessage);
		assertEquals(correlationId, firstResponseMessage.getJMSCorrelationID());
		assertEquals(correlationId, secondResponseMessage.getJMSCorrelationID());
		assertArrayEquals(secondResponseMessage.getBody(byte[].class), firstResponseMessage.getBody(byte[].class));
	}

	@Test
	@DisplayName("an identical command with different payload is rejected")
	void identicalCommandDifferentPayload() throws JMSException {
		// Send to request queue the ElectionContextPayload.
		final String correlationId = UUID.randomUUID().toString();
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, electionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});
		final Message firstResponseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);

		// Send to request queue the modified ElectionContextPayload.
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, modifiedElectionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});
		final Message secondResponseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);

		// Verifications.
		assertNotNull(firstResponseMessage);
		assertEquals(correlationId, firstResponseMessage.getJMSCorrelationID());
		assertNull(secondResponseMessage);
	}

	@Test
	@DisplayName("a payload with invalid signature sends null response and does not save ElectionEventContext")
	void sendNullResponseWithInvalidSignature() throws IOException, SignatureException {
		// Resign with wrong alias.
		final TestSigner wrongSigner = new TestSigner(KEYSTORE_FILENAME_PATH, KEYSTORE_PASSWORD_FILENAME_PATH, Alias.SDM_TALLY);
		wrongSigner.sign(electionEventContextPayload,
				ChannelSecurityContextData.electionEventContext(electionEventContextPayload.getElectionEventContext().electionEventId()));
		final byte[] wrongSignatureElectionContextPayloadBytes = objectMapper.writeValueAsBytes(electionEventContextPayload);

		// Send to request queue the ElectionContextPayload.
		final String correlationId = UUID.randomUUID().toString();

		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, wrongSignatureElectionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});

		// Verifications.
		final Message responseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);
		assertNull(responseMessage);
	}

	@Test
	@DisplayName("a payload with invalid number of verification card IDs does not save request/response and sends null response")
	void sendNullResponseWithInvalidElectionEventContext() {
		// Send to request queue the ElectionContextPayload.
		final String correlationId = UUID.randomUUID().toString();
		jmsTemplate.convertAndSend(CONTROL_COMPONENT_QUEUE_1, invalidElectionContextPayloadBytes, jsmMessage -> {
			jsmMessage.setJMSCorrelationID(correlationId);
			jsmMessage.setStringProperty(MESSAGE_TYPE, ElectionEventContextPayload.class.getName());
			return jsmMessage;
		});

		// Verifications.
		final Message responseMessage = jmsTemplate.receive(VOTING_SERVER_QUEUE);
		assertNull(responseMessage);
	}

	private void saveInDatabase(final ElectionEventContextPayload electionEventContextPayload, final boolean invalid) {
		final GqGroup encryptionGroup = electionEventContextPayload.getEncryptionGroup();
		final ElectionEventContext electionEventContext = electionEventContextPayload.getElectionEventContext();
		final String electionEventId = electionEventContext.electionEventId();

		final ElectionEventEntity savedElectionEventEntity = electionEventService.save(electionEventId, encryptionGroup);

		electionEventContext.verificationCardSetContexts().forEach(verificationCardSetContext -> {
			final String verificationCardSetId = verificationCardSetContext.getVerificationCardSetId();
			final VerificationCardSetEntity verificationCardSetEntity = new VerificationCardSetEntity(verificationCardSetId,
					savedElectionEventEntity);
			verificationCardSetService.save(verificationCardSetEntity);

			final int numberOfVotingCards = invalid ? 10 : verificationCardSetContext.getNumberOfVotingCards();
			IntStream.range(0, numberOfVotingCards).forEach(i -> {
				final VerificationCard verificationCard = new VerificationCard(RANDOM.genRandomString(ID_LENGTH, Base16Alphabet.getInstance()),
						verificationCardSetId, new ElGamalMultiRecipientPublicKey(GroupVector.of(encryptionGroup.getGenerator())));
				verificationCardService.save(verificationCard);
			});
		});
	}

}
