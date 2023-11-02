/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;

class ExactlyOnceCommandTest {
	private static final Random random = RandomFactory.createRandom();
	private static final int RANDOM_SIZE = 32;

	private static Stream<Arguments> nullArgumentProvider() {
		final String correlationId = random.genRandomBase64String(RANDOM_SIZE);

		final String contextId = random.genRandomBase32String(RANDOM_SIZE);
		final String context = random.genRandomBase16String(RANDOM_SIZE);
		final Callable<byte[]> callable = () -> new byte[] { 0b0000001 };
		final byte[] requestContent = new byte[] { 0b0110111 };

		return Stream.of(
				Arguments.of(null, contextId, context, callable, requestContent),
				Arguments.of(correlationId, null, context, callable, requestContent),
				Arguments.of(correlationId, contextId, null, callable, requestContent),
				Arguments.of(correlationId, contextId, context, null, requestContent),
				Arguments.of(correlationId, contextId, context, callable, null)
		);
	}

	@ParameterizedTest
	@MethodSource("nullArgumentProvider")
	void testBuildWithNullParametersThrowsNullPointerException(final String correlationId, final String contextId, final String context,
			final Callable<byte[]> callable, final byte[] requestContent) {
		final ExactlyOnceCommand.Builder<byte[]> builder = new ExactlyOnceCommand.Builder<byte[]>()
				.setCorrelationId(correlationId)
				.setContextId(contextId)
				.setContext(context)
				.setTask(callable)
				.setRequestContent(requestContent);

		assertThrows(NullPointerException.class, builder::build);
	}

	@Test
	void testBuildWithValidParametersDoesNotThrow() {
		final String correlationId = random.genRandomBase64String(RANDOM_SIZE);
		final String contextId = random.genRandomBase32String(RANDOM_SIZE);
		final String context = random.genRandomBase16String(RANDOM_SIZE);
		final Callable<byte[]> callable = () -> new byte[] { 0b0000001 };
		final byte[] requestContent = new byte[] { 0b0110111 };

		final ExactlyOnceCommand.Builder<byte[]> builder = new ExactlyOnceCommand.Builder<byte[]>()
				.setCorrelationId(correlationId)
				.setContextId(contextId)
				.setContext(context)
				.setTask(callable)
				.setRequestContent(requestContent)
				.setSerializer(Function.identity());
		final ExactlyOnceCommand<byte[]> exactlyOnceCommand = assertDoesNotThrow(builder::build);
		assertEquals(correlationId, exactlyOnceCommand.getCorrelationId());
		assertEquals(contextId, exactlyOnceCommand.getContextId());
		assertEquals(context, exactlyOnceCommand.getContext());
		assertEquals(callable, exactlyOnceCommand.getTask());
		assertArrayEquals(requestContent, exactlyOnceCommand.getRequestContent());
	}
}
