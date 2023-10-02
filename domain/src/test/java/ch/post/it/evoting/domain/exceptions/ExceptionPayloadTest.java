/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.exceptions;

import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;

class ExceptionPayloadTest {

	private static final Random RANDOM = RandomFactory.createRandom();
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private String correlationId;
	private int nodeId;
	private Throwable throwable;

	@BeforeEach
	void setup() {
		correlationId = RANDOM.genRandomBase16String(32);
		nodeId = SECURE_RANDOM.nextInt(4) + 1;
		throwable = new Throwable();
	}


	@Test
	void constructWithNullArgumentsThrows() {
		assertThrows(NullPointerException.class, () -> new ExceptionPayload(null, nodeId, throwable));
		assertThrows(NullPointerException.class, () -> new ExceptionPayload(correlationId, nodeId, null));
	}

	@Test
	void constructWithNodeIdNotInRangeThrows() {
		assertThrows(IllegalArgumentException.class, () -> new ExceptionPayload(correlationId, 0, throwable));
		assertThrows(IllegalArgumentException.class, () -> new ExceptionPayload(correlationId, 5, throwable));
	}

	@Test
	void constructWithValidInputCreatesPayload() {
		assertDoesNotThrow(() -> new ExceptionPayload(correlationId, nodeId, throwable));
	}
}
