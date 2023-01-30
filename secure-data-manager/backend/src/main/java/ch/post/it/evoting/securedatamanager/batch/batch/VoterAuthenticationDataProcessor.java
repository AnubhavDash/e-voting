/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.batch.batch;

import static ch.post.it.evoting.securedatamanager.config.commons.config.logevents.ConfigGeneratorLogEvents.GENSVPK_ERROR_GENERATING_VCID;
import static ch.post.it.evoting.securedatamanager.config.commons.config.logevents.ConfigGeneratorLogEvents.GENSVPK_SUCCESS_VCIDS_GENERATED;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.securedatamanager.batch.batch.exceptions.GenerateVotingcardIdException;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.commons.domain.VerificationCardIdValues;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.JobExecutionObjectContext;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.VotersParametersHolder;

/**
 * Executes the batch part of the Voter authentication data process.
 */
@Service
@JobScope
public class VoterAuthenticationDataProcessor implements ItemProcessor<VerificationCardIdValues, GeneratedVotingCardOutput> {

	private static final Logger LOGGER = LoggerFactory.getLogger(VoterAuthenticationDataProcessor.class);
	private final Random random;
	private final VotingCardGenerationJobExecutionContext jobExecutionContext;
	private final String verificationCardSetId;
	private final String votingCardSetId;
	private final VotersParametersHolder holder;

	public VoterAuthenticationDataProcessor(
			@Qualifier("jobExecutionObjectContext")
			final JobExecutionObjectContext objectContext,
			@Value("#{jobExecution}")
			final JobExecution jobExecution,
			final Random random) {
		this.jobExecutionContext = new VotingCardGenerationJobExecutionContext(jobExecution.getExecutionContext());
		this.random = random;
		this.verificationCardSetId = jobExecutionContext.getVerificationCardSetId();
		this.votingCardSetId = jobExecutionContext.getVotingCardSetId();
		this.holder = objectContext.get(jobExecutionContext.getJobInstanceId(), VotersParametersHolder.class);
	}

	@Override
	public GeneratedVotingCardOutput process(final VerificationCardIdValues verificationCardIdValues) throws Exception {
		final String verificationCardId = verificationCardIdValues.getVerificationCardId();
		final String electionEventId = jobExecutionContext.getElectionEventId();

		LOGGER.debug("Generating voting and verification card... [electionEventId {}, verificationCardId {}]", electionEventId, verificationCardId);

		final String votingCardId = generateVotingCardId(electionEventId);
		final String ballotId = jobExecutionContext.getBallotId();

		return GeneratedVotingCardOutput.success(votingCardId, ballotId, electionEventId, verificationCardId, verificationCardSetId);
	}

	private String generateVotingCardId(final String electionEventId) {
		final String votingCardId;

		try {
			votingCardId = random.genRandomBase16String(Constants.BASE16_ID_LENGTH).toLowerCase(Locale.ENGLISH);
			LOGGER.debug("{}. [electionEventId: {}, votingCardSetId: {}, votingCardId: {}]", GENSVPK_SUCCESS_VCIDS_GENERATED.getInfo(),
					electionEventId, votingCardSetId, votingCardId);
		} catch (final Exception e) {
			LOGGER.error("{}. [electionEventId: {}, votingCardSetId: {}]", GENSVPK_ERROR_GENERATING_VCID.getInfo(), electionEventId, votingCardSetId);
			throw new GenerateVotingcardIdException(GENSVPK_ERROR_GENERATING_VCID.getInfo(), e);
		}

		return votingCardId;
	}

}
