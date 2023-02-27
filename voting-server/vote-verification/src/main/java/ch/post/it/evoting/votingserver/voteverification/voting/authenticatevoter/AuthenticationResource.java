/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;

import java.io.IOException;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import ch.post.it.evoting.votingserver.common.Constants;

@RestController
public class AuthenticationResource {

	private final AuthenticationService authenticationService;

	public AuthenticationResource(final AuthenticationService authenticationService) {
		this.authenticationService = authenticationService;
	}

	@GetMapping("electionevent/{electionEventId}/credentialId/{credentialId}/authenticate")
	public String authenticate(
			@PathVariable(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathVariable(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId) throws IOException {

		validateUUID(electionEventId);
		validateUUID(credentialId);

		return authenticationService.authenticate(electionEventId, credentialId).toString();
	}

}
