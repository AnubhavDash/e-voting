/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.votermaterial.ws.application.operation;

import java.net.URI;

import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;
import javax.ws.rs.core.UriBuilderException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.votingserver.commons.beans.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.SemanticErrorException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.SyntaxErrorException;
import ch.post.it.evoting.votingserver.commons.tracking.TrackIdInstance;
import ch.post.it.evoting.votingserver.commons.ui.Constants;
import ch.post.it.evoting.votingserver.commons.util.ValidationUtils;
import ch.post.it.evoting.votingserver.votermaterial.domain.model.credential.Credential;
import ch.post.it.evoting.votingserver.votermaterial.domain.model.credential.CredentialRepository;
import ch.post.it.evoting.votingserver.votermaterial.domain.model.information.VoterInformationRepository;

import jakarta.validation.constraints.NotNull;

/**
 * Service which offers the possibility of creating credentials in the system.
 */
@Path("/credentials")
@Stateless
public class CredentialResource {

	private static final String PATH_GET_VOTER_MATERIALS = "credentials/{credentialId}/";

	private static final Logger LOGGER = LoggerFactory.getLogger(CredentialResource.class);

	@Inject
	private TrackIdInstance trackIdInstance;

	@EJB
	private CredentialRepository credentialRepository;

	@EJB
	private VoterInformationRepository voterInformationRepository;

	/**
	 * Creates a set of identifiers of voter information.
	 *
	 * @param trackingId      - the track id to be used for logging purposes.
	 * @param voterCredential - the information to be stored.
	 * @return The http response of execute the operation. HTTP status code 201 if the request has succeed.
	 * @throws DuplicateEntryException  If voter credential already exists
	 * @throws IllegalArgumentException if there location of the resulting created voter information resource or any of its parameters is null.
	 * @throws UriBuilderException      if the URI of the resulting created voter information cannot be constructed.
	 * @throws SemanticErrorException   if there are semantic errors in json input for voter credential.
	 * @throws SyntaxErrorException     if there are syntax errors in json input for voter credential.
	 */
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	public Response createVoterCredential(
			@HeaderParam(Constants.PARAMETER_X_REQUEST_ID)
			String trackingId,
			@NotNull
			Credential voterCredential) throws DuplicateEntryException, SyntaxErrorException, SemanticErrorException {
		// set the track id to be logged
		trackIdInstance.setTrackId(trackingId);

		// validate input parameter
		ValidationUtils.validate(voterCredential);

		LOGGER.info("Creating the voter credential for tenant: {} and credentialId: {}.", voterCredential.getTenantId(),
				voterCredential.getCredentialId());

		// save the voter credential
		if (credentialRepository.save(voterCredential) != null) {
			// create URI for locating the created resource
			UriBuilder uriBuilder = UriBuilder.fromPath(PATH_GET_VOTER_MATERIALS);
			URI uri = uriBuilder.build(voterCredential.getCredentialId());

			LOGGER.info("Voter credential for tenant: {} and credentialId: {} created.", voterCredential.getTenantId(),
					voterCredential.getCredentialId());

			// return the location of resource
			return Response.created(uri).build();
		}
		return Response.noContent().build();
	}
}
