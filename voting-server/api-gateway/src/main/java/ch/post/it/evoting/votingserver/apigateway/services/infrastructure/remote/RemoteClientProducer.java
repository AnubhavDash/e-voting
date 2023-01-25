/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote;

import javax.enterprise.inject.Produces;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.admin.CertificateServiceClient;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.admin.VoteVerificationAdminClient;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.controlcomponents.MessageBrokerOrchestratorClient;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting.VoteVerificationClient;
import ch.post.it.evoting.votingserver.apigateway.services.infrastructure.remote.voting.VotingWorkflowVotingClient;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.client.RestClientConnectionManager;

/**
 * "Producer" class that centralizes instantiation of all (retrofit) remote service client interfaces
 */
public class RemoteClientProducer {

	private static final String URI_CERTIFICATES_SERVICE = System.getenv("CERTIFICATES_CONTEXT_URL");

	private static final String URI_VERIFICATION_CONTEXT = System.getenv("VERIFICATION_CONTEXT_URL");

	private static final String URI_VOTING_WORKFLOW_CONTEXT = System.getenv("VOTING_WORKFLOW_CONTEXT_URL");

	private static final String URI_MESSAGE_BROKER_ORCHESTRATOR_CONTEXT = System.getenv("MESSAGE_BROKER_ORCHESTRATOR_CONTEXT_URL");

	@Produces
	CertificateServiceClient certificateServiceClient() {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(URI_CERTIFICATES_SERVICE)
				.create(CertificateServiceClient.class);
	}

	@Produces
	VoteVerificationAdminClient voteVerificationAdminClient() {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(URI_VERIFICATION_CONTEXT)
				.create(VoteVerificationAdminClient.class);
	}

	@Produces
	VotingWorkflowVotingClient votingWorkflowVotingClient() {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(URI_VOTING_WORKFLOW_CONTEXT)
				.create(VotingWorkflowVotingClient.class);
	}

	@Produces
	MessageBrokerOrchestratorClient messageBrokerOrchestratorClient() {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(URI_MESSAGE_BROKER_ORCHESTRATOR_CONTEXT)
				.create(MessageBrokerOrchestratorClient.class);
	}

	@Produces
	VoteVerificationClient voteVerificationClient() {
		return RestClientConnectionManager.getInstance()
				.getRestClientWithJacksonConverter(URI_VERIFICATION_CONTEXT)
				.create(VoteVerificationClient.class);
	}

	@Produces
	ObjectMapper objectMapper() {
		return DomainObjectMapper.getNewInstance();
	}
}
