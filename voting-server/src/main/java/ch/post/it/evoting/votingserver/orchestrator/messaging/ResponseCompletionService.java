/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator.messaging;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

@Service
public class ResponseCompletionService {

	private static final Logger LOGGER = LoggerFactory.getLogger(ResponseCompletionService.class);
	private final Serializer serializer;
	private final Cache<String, CachedElement<?>> cache;

	@Value("${responseCompletion.defaultTimeout:120}")
	private long defaultCompletionTimout;

	public ResponseCompletionService(final Serializer serializer,
			@Value("${responseCompletionService.cache-timeout:10}")
			final long cacheTimeout) {
		this.serializer = serializer;
		this.cache = Caffeine.newBuilder()
				.expireAfterWrite(cacheTimeout, TimeUnit.MINUTES)
				.removalListener((key, value, cause) -> {
					if (cause.wasEvicted()) {
						LOGGER.debug("response completion evicted from cache. [correlationId : {}]", key);
					}
				})
				.build();
	}

	@SuppressWarnings("unchecked")
	public <T> void notifyResponseCompleted(final String correlationId, final T response) {
		checkNotNull(correlationId);
		checkNotNull(response);

		final CachedElement<T> cachedElement = (CachedElement<T>) cache.getIfPresent(correlationId);

		if (cachedElement != null) {
			cachedElement.completableFuture().complete(response);
			cache.invalidate(correlationId);
		} else {
			//broadcast to other instances
			produceMessageToBroadcastQueue(correlationId, response);
		}
	}

	@SuppressWarnings("unchecked")
	public <T> ResponseCompletionCompletableFuture<T> registerForResponseCompletion(final String correlationId, final Class<T> clazz) {
		checkNotNull(correlationId);
		checkNotNull(clazz);

		if (cache.getIfPresent(correlationId) != null) {
			throw new IllegalStateException(
					String.format("a registration for given correlationId already exist. [correlationId: %s]", correlationId));
		}

		return (ResponseCompletionCompletableFuture<T>) cache.get(correlationId,
				string -> new CachedElement<>(new ResponseCompletionCompletableFuture<>(defaultCompletionTimout), clazz, null)).completableFuture();
	}

	@SuppressWarnings("unchecked")
	public <T> ResponseCompletionCompletableFuture<T> registerForResponseCompletion(final String correlationId,
			final TypeReference<T> typeReference) {
		checkNotNull(correlationId);
		checkNotNull(typeReference);

		if (cache.getIfPresent(correlationId) != null) {
			throw new IllegalStateException(
					String.format("a registration for given correlationId already exist. [correlationId: %s]", correlationId));
		}

		return (ResponseCompletionCompletableFuture<T>) cache.get(correlationId,
						string -> new CachedElement<>(new ResponseCompletionCompletableFuture<>(defaultCompletionTimout), null, typeReference))
				.completableFuture();
	}

	public void unregisterResponseCompletion(final String correlationId) {
		checkNotNull(correlationId);
		cache.invalidate(correlationId);
	}

	private <T> void produceMessageToBroadcastQueue(final String correlationId, final T message) {
		checkNotNull(correlationId);
		checkNotNull(message);

		final byte[] payload = serializer.serialize(message);

		throw new UnsupportedOperationException("not yet implemented");
	}

	@SuppressWarnings("unchecked")
	private <T> void consumeMessageFromBroadcastQueue(final String correlationId, final byte[] message) {
		checkNotNull(correlationId);
		checkNotNull(message);

		/* This method should listen from queue to broadcast within all PODS of the voting server */

		final CachedElement<T> cachedElement = (CachedElement<T>) cache.getIfPresent(correlationId);

		if (cachedElement != null) {
			final T o;
			if (cachedElement.clazz != null) {
				o = serializer.deserialize(message, cachedElement.clazz);
			} else {
				o = serializer.deserialize(message, cachedElement.typeReference);
			}
			cachedElement.completableFuture().complete(o);
			cache.invalidate(correlationId);
		}
	}

	private record CachedElement<T>(ResponseCompletionCompletableFuture<T> completableFuture, Class<T> clazz, TypeReference<T> typeReference) {
		public CachedElement {
			checkNotNull(completableFuture);
			checkState(clazz != null ^ typeReference != null,
					"Either clazz or typeReference (xor) should by specified to deserialize the T element.");
		}
	}
}
