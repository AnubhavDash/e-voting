/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.Context;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.domain.configuration.BallotDataPayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * Web service for handling ballot data resources.
 */
@RestController
@RequestMapping("vv/api/v1/configuration/ballotdata")
public class BallotDataResource {

	private final VoteVerificationAdminClient voteVerificationAdminClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	BallotDataResource(
			final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("electionevent/{electionEventId}/ballot/{ballotId}")
	public void uploadBallotData(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_BALLOT_ID)
			final String ballotId,
			@RequestBody
			final BallotDataPayload ballotDataPayload,
			@Context
			final HttpServletRequest request) throws IOException {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);

		voteVerificationAdminClient.uploadBallotData(electionEventId, ballotId, ballotDataPayload, xForwardedFor).execute();
	}

}
