/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.security.SignatureException;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationDataPayload;
import ch.post.it.evoting.votingserver.commons.ui.Constants;

@Stateless
@Path("api/v1/configuration/voterauthenticationdata")
public class VoterAuthenticationDataResource {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterAuthenticationDataResource.class);

	private final SignatureKeystore<Alias> signatureKeystoreService;
	private final VoterAuthenticationDataService voterAuthenticationDataService;

	@Inject
	public VoterAuthenticationDataResource(
			final SignatureKeystore<Alias> signatureKeystoreService,
			final VoterAuthenticationDataService voterAuthenticationDataService) {
		this.signatureKeystoreService = signatureKeystoreService;
		this.voterAuthenticationDataService = voterAuthenticationDataService;
	}

	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Path("/electionevent/{electionEventId}/verificationcardset/{verificationCardSetId}")
	public Response saveVoterAuthenticationData(
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_VERIFICATION_CARD_SET_ID)
			final String verificationCardSetId,
			@NotNull
			final SetupComponentVoterAuthenticationDataPayload setupComponentVoterAuthenticationDataPayload) {

		validateUUID(electionEventId);
		validateUUID(verificationCardSetId);
		checkArgument(electionEventId.equals(setupComponentVoterAuthenticationDataPayload.getElectionEventId()),
				"The request's election event id must match the payload's election event id.");
		checkArgument(verificationCardSetId.equals(setupComponentVoterAuthenticationDataPayload.getVerificationCardSetId()),
				"The request's verification card set id must match the payload's verification card set id.");

		LOGGER.debug("Verifying voter authentication data payload signature... [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
				verificationCardSetId);
		verifyPayloadSignature(setupComponentVoterAuthenticationDataPayload);

		LOGGER.debug("Saving all voter authentication data... [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
				verificationCardSetId);
		voterAuthenticationDataService.saveAllVoterAuthenticationData(setupComponentVoterAuthenticationDataPayload);

		return Response.ok().build();
	}

	@GET
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Path("electionevent/{electionEventId}/credentialid/{credentialId}")
	public SetupComponentVoterAuthenticationData getVoterAuthenticationData(
			@PathParam(Constants.PARAMETER_VALUE_ELECTION_EVENT_ID)
			final String electionEventId,
			@PathParam(Constants.PARAMETER_VALUE_CREDENTIAL_ID)
			final String credentialId) {

		validateUUID(electionEventId);
		checkNotNull(credentialId);

		LOGGER.debug("Retrieving voter authentication data... [electionEventId: {}, credentialId: {}]", electionEventId, credentialId);

		return voterAuthenticationDataService.getVoterAuthenticationData(electionEventId, credentialId);
	}

	private void verifyPayloadSignature(final SetupComponentVoterAuthenticationDataPayload setupComponentVoterAuthenticationDataPayload) {
		final String electionEventId = setupComponentVoterAuthenticationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVoterAuthenticationDataPayload.getVerificationCardSetId();

		final CryptoPrimitivesSignature signature = setupComponentVoterAuthenticationDataPayload.getSignature();
		checkState(signature != null,
				"The signature of the setup component voter authentication data payload is null. [electionEventId: %s, verificationCardSetId: %s]",
				electionEventId, verificationCardSetId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentVoterAuthenticationData(electionEventId,
				verificationCardSetId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, setupComponentVoterAuthenticationDataPayload,
					additionalContextData, signature.signatureContents());

		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format(
							"Couldn't verify the signature of the setup component voter authentication data payload. [electionEventId: %s, verificationCardSetId: %s]",
							electionEventId, verificationCardSetId), e);
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(SetupComponentVoterAuthenticationDataPayload.class,
					String.format("[electionEventId: %s, verificationCardSetId: %s]", electionEventId, verificationCardSetId));
		}
	}

}
