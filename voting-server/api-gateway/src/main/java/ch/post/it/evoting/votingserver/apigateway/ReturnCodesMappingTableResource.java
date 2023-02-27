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

import ch.post.it.evoting.domain.configuration.SetupComponentCMTablePayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * Web service for handling return codes mapping table resources
 */
@RestController
@RequestMapping("/vv")
public class ReturnCodesMappingTableResource {

	private final VoteVerificationAdminClient voteVerificationAdminClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	public ReturnCodesMappingTableResource(final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("api/v1/configuration/returncodesmappingtable/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	public void saveReturnCodesMappingTable(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@RequestBody
			final SetupComponentCMTablePayload setupComponentCMTablePayload,
			@Context
			final HttpServletRequest request) throws IOException {

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);

		voteVerificationAdminClient.saveReturnCodesMappingTable(electionEventId, verificationCardSetId, setupComponentCMTablePayload, xForwardedFor)
				.execute();
	}
}
