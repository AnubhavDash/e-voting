/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.infrastructure.remote.producer;

import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RestClientConnectionManager;

/**
 * "Producer" class that centralizes instantiation of all (retrofit) remote service client interfaces
 */
public class RemoteClientProducer {

	private RemoteClientProducer() {
		// Intentionally left blank.
	}

	public static <T> T createRestClient(final String url, final Class<T> clazz) {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(url)
				.create(clazz);
	}
}
