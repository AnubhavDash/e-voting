/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;

import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;

@DisplayName("Messages calling")
class MessagesTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();

	private String correlationId;
	private byte[] messageContent;

	@BeforeEach
	void setup() {
		correlationId = RANDOM.genRandomString(ID_LENGTH, base16Alphabet);
		messageContent = RANDOM.genRandomString(100, base16Alphabet).getBytes(StandardCharsets.UTF_8);
	}

	@Test
	@DisplayName("createMessage with null arguments throws a NullPointerException")
	void createMessageWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> Messages.createMessage(null, messageContent));
		assertThrows(NullPointerException.class, () -> Messages.createMessage(correlationId, null));
	}

	@Test
	@DisplayName("createMessage with valid input creates message")
	void createMessageWithValidInputCreatesMessage() {
		final Message message = assertDoesNotThrow(() -> Messages.createMessage(correlationId, messageContent));
		assertNotNull(message.getMessageProperties());
		assertEquals(correlationId, message.getMessageProperties().getCorrelationId());
		assertArrayEquals(messageContent, message.getBody());
	}
}
