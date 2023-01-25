/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votingworkflow.services.infrastructure.remote;

import javax.enterprise.inject.Produces;

import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RestClientConnectionManager;

/**
 * "Producer" class that centralizes instantiation of all (retrofit) remote service client interfaces
 */
public class RemoteClientProducer {

	private static final String VERIFICATION_CONTEXT_URL = System.getenv("VERIFICATION_CONTEXT_URL");

	private static <T> T createRestClient(String url, Class<T> clazz) {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(url)
				.create(clazz);
	}

	@Produces
	VoteVerificationClient verificationClient() {
		return createRestClient(VERIFICATION_CONTEXT_URL, VoteVerificationClient.class);
	}
}
