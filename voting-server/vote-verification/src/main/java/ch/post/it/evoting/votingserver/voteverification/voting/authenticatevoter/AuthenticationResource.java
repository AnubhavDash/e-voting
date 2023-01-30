/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.voting.authenticatevoter;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;

@Stateless
@Path("electionevent/{electionEventId}/credentialId/{credentialId}")
public class AuthenticationResource {

	private final TrackIdInstance trackIdInstance;
	private final AuthenticationService authenticationService;

	@Inject
	public AuthenticationResource(
			final TrackIdInstance trackIdInstance,
			final AuthenticationService authenticationService) {
		this.trackIdInstance = trackIdInstance;
		this.authenticationService = authenticationService;
	}

	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@Path("/authenticate")
	public String authenticate(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			final String trackingId,
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId) throws ResourceNotFoundException, IOException {

		// Set the track id to be logged.
		trackIdInstance.setTrackId(trackingId);

		validateUUID(electionEventId);
		checkNotNull(credentialId);

		return authenticationService.authenticate(electionEventId, credentialId).toString();
	}

}
