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

import ch.post.it.evoting.domain.configuration.SetupComponentVerificationCardKeystoresPayload;
import ch.post.it.evoting.votingserver.common.Constants;

/**
 * Web service for handling verification card data resources.
 */
@RestController
@RequestMapping("vv/verificationcarddata")
public class VerificationCardDataResource {

	private final VoteVerificationAdminClient voteVerificationAdminClient;
	private final XForwardedForFactory xForwardedForFactory = XForwardedForFactoryImpl.getInstance();

	VerificationCardDataResource(
			final VoteVerificationAdminClient voteVerificationAdminClient) {
		this.voteVerificationAdminClient = voteVerificationAdminClient;
	}

	@PostMapping("api/v1/configuration/setupcomponentverificationcardkeystores/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	public void uploadSetupComponentVerificationCardKeystores(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@RequestBody
			final SetupComponentVerificationCardKeystoresPayload setupComponentVerificationCardKeystoresPayload,
			@Context
			final HttpServletRequest request) throws IOException {

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);

		final String xForwardedFor = xForwardedForFactory.newXForwardedFor(request);

		voteVerificationAdminClient.uploadSetupComponentVerificationCardKeystores(electionEventId, verificationCardSetId,
				setupComponentVerificationCardKeystoresPayload, xForwardedFor).execute();
	}

}
