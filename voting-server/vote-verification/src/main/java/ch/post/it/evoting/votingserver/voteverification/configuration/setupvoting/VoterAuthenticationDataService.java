/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import javax.ejb.Stateless;
import javax.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationData;
import ch.post.it.evoting.domain.configuration.SetupComponentVoterAuthenticationDataPayload;
import ch.post.it.evoting.votingserver.commons.ui.ws.rs.exceptions.DuplicateEntryException;

@Stateless
public class VoterAuthenticationDataService {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterAuthenticationDataService.class);

	private final VoterAuthenticationDataRepository voterAuthenticationDataRepository;

	@Inject
	public VoterAuthenticationDataService(final VoterAuthenticationDataRepository voterAuthenticationDataRepository) {
		this.voterAuthenticationDataRepository = voterAuthenticationDataRepository;
	}

	public void saveAllVoterAuthenticationData(final SetupComponentVoterAuthenticationDataPayload setupComponentVoterAuthenticationDataPayload) {
		checkNotNull(setupComponentVoterAuthenticationDataPayload);

		final String electionEventId = setupComponentVoterAuthenticationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVoterAuthenticationDataPayload.getVerificationCardSetId();

		setupComponentVoterAuthenticationDataPayload.getSetupComponentVoterAuthenticationData()
				.forEach(setupComponentVoterAuthenticationData -> {
					final String votingCardSetId = setupComponentVoterAuthenticationData.votingCardSetId();
					final String ballotBoxId = setupComponentVoterAuthenticationData.ballotBoxId();
					final String ballotId = setupComponentVoterAuthenticationData.ballotId();
					final String verificationCardId = setupComponentVoterAuthenticationData.verificationCardId();
					final String votingCardId = setupComponentVoterAuthenticationData.votingCardId();
					final String credentialId = setupComponentVoterAuthenticationData.credentialId();
					final VoterAuthenticationDataEntity voterAuthenticationDataEntity = new VoterAuthenticationDataEntity(electionEventId,
							verificationCardSetId, votingCardSetId, ballotBoxId, ballotId, verificationCardId, votingCardId, credentialId);

					try {
						voterAuthenticationDataRepository.save(voterAuthenticationDataEntity);
					} catch (final DuplicateEntryException e) {
						throw new IllegalStateException("Failed to save voter authentication data.");
					}
				});

		LOGGER.info("Successfully saved all voter authentication data. [electionEventId: {}, verificationCardSetId: {}]", electionEventId,
				verificationCardSetId);
	}

	public SetupComponentVoterAuthenticationData getVoterAuthenticationData(final String electionEventId, final String credentialId) {
		validateUUID(electionEventId);
		checkNotNull(credentialId);

		final VoterAuthenticationDataEntity voterAuthenticationDataEntity =
				voterAuthenticationDataRepository.findByElectionEventIdAndCredentialId(electionEventId, credentialId)
						.orElseThrow(() -> new IllegalStateException(
								String.format("No voter authentication data entity found. [electionEventId: %s, credentialId: %s]", electionEventId,
										credentialId)));
		LOGGER.info("Retrieved voter authentication data.[electionEventId: {}, credentialId: {}]", electionEventId, credentialId);

		return new SetupComponentVoterAuthenticationData(
				electionEventId,
				voterAuthenticationDataEntity.getVerificationCardSetId(),
				voterAuthenticationDataEntity.getVotingCardSetId(),
				voterAuthenticationDataEntity.getBallotBoxId(),
				voterAuthenticationDataEntity.getBallotId(),
				voterAuthenticationDataEntity.getVerificationCardId(),
				voterAuthenticationDataEntity.getVotingCardId(),
				credentialId
		);
	}

}
