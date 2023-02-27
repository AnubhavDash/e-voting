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

import ch.post.it.evoting.cryptoprimitives.domain.mixnet.SetupComponentPublicKeysPayload;
import ch.post.it.evoting.votingserver.common.Constants;

@RestController
@RequestMapping("vv")
public class SetupComponentPublicKeysResource {

	private final VoteVerificationAdminClient voteVerificationAdminClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	public SetupComponentPublicKeysResource(final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("api/v1/configuration/setupkeys/electionevent/{electionEventId}")
	public void uploadSetupComponentPublicKeys(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@RequestBody
			final SetupComponentPublicKeysPayload setupComponentPublicKeysPayload,
			@Context
			final HttpServletRequest request) throws IOException {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);
		voteVerificationAdminClient.uploadSetupComponentPublicKeys(electionEventId, setupComponentPublicKeysPayload, xForwardedFor).execute();
	}

}
