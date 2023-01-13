/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.job.flow.support.SimpleFlow;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.CompositeItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;

import ch.post.it.evoting.securedatamanager.batch.batch.GeneratedVotingCardOutput;
import ch.post.it.evoting.securedatamanager.batch.batch.NodeContributions;
import ch.post.it.evoting.securedatamanager.batch.batch.NodeContributionsProcessor;
import ch.post.it.evoting.securedatamanager.batch.batch.VoterAuthenticationDataProcessor;
import ch.post.it.evoting.securedatamanager.batch.batch.VotingCardGenerationJobExecutionContext;
import ch.post.it.evoting.securedatamanager.batch.batch.listeners.VotingCardGeneratedOutputWriterListener;
import ch.post.it.evoting.securedatamanager.batch.batch.readers.NodeContributionsReader;
import ch.post.it.evoting.securedatamanager.batch.batch.readers.OutputQueueReader;
import ch.post.it.evoting.securedatamanager.batch.batch.readers.VerificationCardIdValuesReader;
import ch.post.it.evoting.securedatamanager.batch.batch.writers.CompositeOutputWriter;
import ch.post.it.evoting.securedatamanager.batch.batch.writers.GeneratedVotingCardOutputWriter;
import ch.post.it.evoting.securedatamanager.batch.batch.writers.PrintingDataWriter;
import ch.post.it.evoting.securedatamanager.batch.batch.writers.VoterInformationWriter;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.commons.domain.VerificationCardIdValues;
import ch.post.it.evoting.securedatamanager.config.engine.commands.progress.ProgressManager;
import ch.post.it.evoting.securedatamanager.config.engine.commands.voters.NodeContributionsPath;

/**
 * Configuration class for voting card generation jobs
 */
@Configuration("configuration-job-config")
public class ConfigJobConfig {

	@Bean
	@ConditionalOnProperty("role.isConfig")
	Job job(final CommonBatchInfrastructure commonBatchInfrastructure, final Step readNodeContributionsStep, final Step generateVotingCardStep,
			final Step writeVotingCardOutputStep, final TaskExecutor stepExecutor, final JobExecutionListener jobExecutionListener,
			final Step prepareJobExecutionContextStep, final Step prepareVotingCardGenerationDataStep) {

		final SimpleFlow preProcessingFlow = (SimpleFlow) preProcessingFlow(prepareJobExecutionContextStep,
				prepareVotingCardGenerationDataStep).build();
		try {
			preProcessingFlow.afterPropertiesSet();
		} catch (final Exception e) {
			throw new IllegalStateException("Unable to call afterPropertiesSet() on preProcessingFlow.");
		}

		final SimpleFlow readAndGenerationFlow = (SimpleFlow) readAndGenerationFlow(readNodeContributionsStep, generateVotingCardStep,
				writeVotingCardOutputStep, stepExecutor).build();
		try {
			readAndGenerationFlow.afterPropertiesSet();
		} catch (final Exception e) {
			throw new IllegalStateException("Unable to call afterPropertiesSet() on readAndGenerationFlow.");
		}

		return commonBatchInfrastructure
				.getJobBuilder(Constants.VOTING_CARD_SET_GENERATION, new RunIdIncrementer(), jobExecutionListener)
				.start(preProcessingFlow)
				.next(readAndGenerationFlow)
				.end()
				.build();
	}

	@Bean
	@JobScope
	CompositeOutputWriter compositeOutputWriter(final CommonBatchInfrastructure commonBatchInfrastructure,
			@Value("#{jobExecutionContext['" + Constants.BASE_PATH + "']}")
			final String outputPath,
			@Value("#{jobExecutionContext['" + Constants.VOTING_CARD_SET_ID + "']}")
			final String votingCardSetId,
			@Value("#{jobExecutionContext['" + Constants.VERIFICATION_CARD_SET_ID + "']}")
			final String verificationCardSetId,
			@Value("${maximum.number.credentials.per.file:1000}")
			final int maxNumCredentialsPerFile) {

		final CompositeOutputWriter writer = new CompositeOutputWriter();
		writer.setDelegates(Arrays.asList(
				voterInformationWriter(commonBatchInfrastructure, outputPath, votingCardSetId, verificationCardSetId, maxNumCredentialsPerFile),
				printingDataWriter(commonBatchInfrastructure, outputPath, votingCardSetId, verificationCardSetId)));
		return writer;
	}

	private PrintingDataWriter printingDataWriter(final CommonBatchInfrastructure commonBatchInfrastructure, final String baseOutputPath,
			final String votingCardSetId, final String verificationCardSetId) {

		final Path path = commonBatchInfrastructure.getDataSerializationProvider(baseOutputPath, votingCardSetId, verificationCardSetId)
				.getTempPrintingData("");

		return new PrintingDataWriter(path);
	}

	@Bean
	@JobScope
	NodeContributionsReader nodeContributionsReader(final CommonBatchInfrastructure commonBatchInfrastructure,
			@Value("#{jobExecutionContext['" + Constants.BASE_PATH + "']}")
			final String basePath,
			@Value("#{jobExecution}")
			final JobExecution jobExecution) {

		final VotingCardGenerationJobExecutionContext jobExecutionContext = new VotingCardGenerationJobExecutionContext(
				jobExecution.getExecutionContext());

		final List<NodeContributionsPath> allComputeInputAndOutputFiles = commonBatchInfrastructure
				.getDataSerializationProvider(basePath, jobExecutionContext.getVotingCardSetId(), jobExecutionContext.getVerificationCardSetId())
				.getNodeContributions();

		return new NodeContributionsReader(allComputeInputAndOutputFiles);
	}

	/**
	 * This step loads all input data received from the request into the Spring Batch job execution context.
	 */
	@Bean
	public Step prepareJobExecutionContextStep(final CommonBatchInfrastructure commonBatchInfrastructure,
			final Tasklet prepareJobExecutionContextTasklet) {
		return commonBatchInfrastructure.getStepBuilder("prepareExecutionContext").tasklet(prepareJobExecutionContextTasklet).build();
	}

	/**
	 * This step generates an extended Spring Batch job execution context.
	 */
	@Bean
	public Step prepareVotingCardGenerationDataStep(final CommonBatchInfrastructure commonBatchInfrastructure,
			final Tasklet prepareVotingCardGenerationDataTasklet) {
		return commonBatchInfrastructure.getStepBuilder("prepareVotingCardGenerationDataStep").tasklet(prepareVotingCardGenerationDataTasklet)
				.build();
	}

	/**
	 * This step generates a list of verificationCardIds from the node contributions.
	 */
	@Bean
	@ConditionalOnProperty("role.isConfig")
	public Step readNodeContributionsStep(final ItemWriter<List<VerificationCardIdValues>> computedValuesWriter,
			final CommonBatchInfrastructure commonBatchInfrastructure, final NodeContributionsReader nodeContributionsReader,
			final NodeContributionsProcessor nodeContributionsProcessor, final StepExecutionListener nodeContributionsStepListener) {
		final CompositeItemWriter<List<VerificationCardIdValues>> compositeVerificationCardIdValuesWriter = new CompositeItemWriter<>();
		compositeVerificationCardIdValuesWriter.setDelegates(Collections.singletonList(computedValuesWriter));

		return commonBatchInfrastructure
				.getStepBuilder("readNodeContributionsStep")
				.<NodeContributions, List<VerificationCardIdValues>>chunk(1)
				.reader(nodeContributionsReader)
				.processor(nodeContributionsProcessor)
				.writer(compositeVerificationCardIdValuesWriter)
				.listener(nodeContributionsStepListener)
				.build();
	}

	/**
	 * This step generates the Spring Batch part of the voting cards and puts them in a queue used as a buffer for writing to the various output
	 * files.
	 */
	@Bean
	public Step generateVotingCardStep(final CommonBatchInfrastructure commonBatchInfrastructure,
			final VerificationCardIdValuesReader verificationCardIdValuesReader,
			final VoterAuthenticationDataProcessor voterAuthenticationDataProcessor,
			final GeneratedVotingCardOutputWriter generatedVotingCardOutputWriter,
			final TaskExecutor stepExecutor, final StepExecutionListener votingCardGenerationStepListener,
			@Value("${spring.batch.steps.concurrency:4}")
			final String stepConcurrency) {
		return commonBatchInfrastructure
				.getStepBuilder("generateVotingCardStep")
				.<VerificationCardIdValues, GeneratedVotingCardOutput>chunk(1)
				.reader(verificationCardIdValuesReader)
				.processor(voterAuthenticationDataProcessor)
				.writer(generatedVotingCardOutputWriter)
				.taskExecutor(stepExecutor)
				.throttleLimit(Integer.parseInt(stepConcurrency))
				.listener(votingCardGenerationStepListener)
				.build();
	}

	/**
	 * This step writes the Spring Batch part of the voting cards to the various output files.
	 */
	@Bean
	public Step writeVotingCardOutputStep(final CommonBatchInfrastructure commonBatchInfrastructure,
			final OutputQueueReader generationOutputQueueReader,
			final CompositeOutputWriter compositeOutputWriter,
			final VotingCardGeneratedOutputWriterListener votingCardGeneratedOutputWriterListener) {
		return commonBatchInfrastructure.getStepBuilder("writeVotingCardOutputStep").<GeneratedVotingCardOutput, GeneratedVotingCardOutput>chunk(1)
				.reader(generationOutputQueueReader)
				.writer(compositeOutputWriter)
				.listener(votingCardGeneratedOutputWriterListener).build();
	}

	@Bean
	@JobScope
	GeneratedVotingCardOutputWriter generatedVotingCardOutputWriter(final BlockingQueue<GeneratedVotingCardOutput> generationOutputQueue) {
		return new GeneratedVotingCardOutputWriter(generationOutputQueue);
	}

	@Bean
	@JobScope
	VotingCardGeneratedOutputWriterListener votingCardGeneratedOutputWriterListener(final ProgressManager progressManager,
			@Value("#{jobExecutionContext['" + Constants.JOB_INSTANCE_ID + "']}")
			final String jobInstanceId,
			@Value("#{jobExecution}")
			final JobExecution jobExecution) {

		return new VotingCardGeneratedOutputWriterListener(UUID.fromString(jobInstanceId), jobExecution.getExecutionContext(), progressManager);
	}

	@Bean
	@JobScope
	BlockingQueue<GeneratedVotingCardOutput> generationOutputQueue() {
		return new LinkedBlockingQueue<>();
	}

	@Bean
	@JobScope
	OutputQueueReader generationOutputQueueReader(final BlockingQueue<GeneratedVotingCardOutput> generationOutputQueue) {
		return new OutputQueueReader(generationOutputQueue);
	}

	@Bean
	@JobScope
	BlockingQueue<VerificationCardIdValues> verificationCardIdValuesQueue(
			@Value("${spring.batch.steps.queue.capacity:1000}")
			final int queueCapacity) {
		return new LinkedBlockingQueue<>(queueCapacity);
	}

	protected FlowBuilder<Flow> readAndGenerationFlow(final Step readNodeContributionsStep, final Step generateVotingCardStep,
			final Step writeVotingCardOutputStep, final TaskExecutor stepExecutor) {
		final Flow readFlow = new FlowBuilder<Flow>("readFlow").start(readNodeContributionsStep).end();
		final Flow generationFlow = new FlowBuilder<Flow>("generationFlow").start(generateVotingCardStep).end();
		final Flow writingFlow = new FlowBuilder<Flow>("writingFlow").start(writeVotingCardOutputStep).end();

		return new FlowBuilder<Flow>("processingFlow").split(stepExecutor).add(readFlow, generationFlow, writingFlow);
	}

	protected FlowBuilder<Flow> postProcessingFlow(final Step writeVerificationDataStep) {
		return new FlowBuilder<Flow>("endFlow").start(writeVerificationDataStep);
	}

	protected FlowBuilder<Flow> preProcessingFlow(final Step prepareJobExecutionContextStep, final Step prepareVotingCardGenerationDataStep) {
		return new FlowBuilder<Flow>("preparation").from(prepareJobExecutionContextStep).next(prepareVotingCardGenerationDataStep);
	}

	protected VoterInformationWriter voterInformationWriter(final CommonBatchInfrastructure commonBatchInfrastructure, final String basePath,
			final String votingCardSetId, final String verificationCardSetId, final int maxNumCredentialsPerFile) {
		final Path path = commonBatchInfrastructure.getDataSerializationProvider(basePath, votingCardSetId, verificationCardSetId)
				.getVoterInformation();
		return new VoterInformationWriter(path, maxNumCredentialsPerFile);
	}
}
