/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.Context;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * Web service for handling election event context resources
 */
@RestController
@RequestMapping("/vv")
public class ElectionEventContextResource {

	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();
	private final VoteVerificationAdminClient voteVerificationAdminClient;

	public ElectionEventContextResource(final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("api/v1/configuration/electioncontext/electionevent/{electionEventId}")
	public void uploadElectionEventContext(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@RequestBody
			final ElectionEventContextPayload electionEventContextPayload,
			@Context
			final HttpServletRequest request) throws IOException {

		validateUUID(electionEventId);

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);
		voteVerificationAdminClient.uploadElectionEventContext(electionEventId, electionEventContextPayload, xForwardedFor).execute();
	}

}
