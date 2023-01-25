/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.batch.batch;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import ch.post.it.evoting.securedatamanager.config.commons.config.exceptions.CreateVotingCardSetException;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.JobExecutionObjectContext;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.VotersHolderInitializer;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.VotersParametersHolder;

@Component
public class PrepareVotingCardGenerationDataTasklet implements Tasklet {

	private static final Logger LOGGER = LoggerFactory.getLogger(PrepareVotingCardGenerationDataTasklet.class);

	private final JobExecutionObjectContext stepExecutionObjectContext;
	private final VotersHolderInitializer votersHolderInitializer;

	public PrepareVotingCardGenerationDataTasklet(final JobExecutionObjectContext stepExecutionObjectContext,
			final VotersHolderInitializer votersHolderInitializer) {
		this.stepExecutionObjectContext = stepExecutionObjectContext;
		this.votersHolderInitializer = votersHolderInitializer;
	}

	@Override
	public RepeatStatus execute(final StepContribution contribution, final ChunkContext chunkContext) throws Exception {

		try {
			final VotingCardGenerationJobExecutionContext jobExecutionContext = new VotingCardGenerationJobExecutionContext(
					chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext());

			final String jobInstanceId = jobExecutionContext.getJobInstanceId();
			final VotersParametersHolder parametersHolder = stepExecutionObjectContext.get(jobInstanceId, VotersParametersHolder.class);
			final VotersParametersHolder updatedParametersHolder;
			updatedParametersHolder = votersHolderInitializer.init(parametersHolder);
			stepExecutionObjectContext.put(jobInstanceId, updatedParametersHolder, VotersParametersHolder.class);

		} catch (final CreateVotingCardSetException e) {
			LOGGER.error("Failed to generate card set data pack.", e);
			throw e;
		} catch (final Exception e) {
			LOGGER.error("Prepare voting card generation task failed.", e);
			throw e;
		}

		return RepeatStatus.FINISHED;
	}

}
