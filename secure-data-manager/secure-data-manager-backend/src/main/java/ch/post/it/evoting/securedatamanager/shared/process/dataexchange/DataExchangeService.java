/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.process.dataexchange;

import static ch.post.it.evoting.securedatamanager.shared.Constants.DATE_TIME_FORMAT_PATTERN;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import ch.post.it.evoting.securedatamanager.shared.process.PathResolver;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowExceptionCode;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowExceptionHandler;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowService;
import ch.post.it.evoting.securedatamanager.shared.workflow.WorkflowStep;

@Service
public class DataExchangeService {
	private static final Logger LOGGER = LoggerFactory.getLogger(DataExchangeService.class);

	private final PathResolver pathResolver;
	private final ExecutorService executorService;
	private final WorkflowService workflowService;
	private final ImportExportService importExportService;
	private final WorkflowExceptionHandler workflowExceptionHandler;

	public DataExchangeService(
			final PathResolver pathResolver,
			final ExecutorService executorService,
			final WorkflowService workflowService,
			final ImportExportService importExportService,
			final WorkflowExceptionHandler workflowExceptionHandler) {
		this.pathResolver = pathResolver;
		this.executorService = executorService;
		this.workflowService = workflowService;
		this.importExportService = importExportService;
		this.workflowExceptionHandler = workflowExceptionHandler;
	}

	public void exportSDMData(final String electionEventId, final int exchangeIndex) {

		LOGGER.debug("Exporting SDM data... [electionEventId: {}, exchangeIndex: {}]", electionEventId, exchangeIndex);

		final WorkflowStep exportWorkflowStep = WorkflowStep.getExportStep(exchangeIndex);
		workflowService.notifyInProgress(exportWorkflowStep);

		CompletableFuture.runAsync(() -> importExportService.exportElectionEventData(electionEventId, exchangeIndex), executorService)
				.whenComplete((unused, throwable) -> {
					if (throwable == null) {
						LOGGER.info("SDM data successfully exported. [electionEventId: {}, workflowStep: {}]", electionEventId, exportWorkflowStep);
						workflowService.notifyComplete(exportWorkflowStep);
					} else {
						final WorkflowExceptionCode exceptionCode = workflowExceptionHandler.handleException(exportWorkflowStep, throwable);
						workflowService.notifyError(exportWorkflowStep, exceptionCode);
						LOGGER.error("SDM data export failed. [electionEventId: {}, workflowStep: {}]", electionEventId, exportWorkflowStep,
								throwable);
					}
				});

	}

	public void importSDMData(final int exchangeIndex, final MultipartFile zip) {
		final WorkflowStep importWorkflowStep = WorkflowStep.getImportStep(exchangeIndex);

		LOGGER.debug("Importing SDM data... [exchangeIndex: {}, workflowStep: {}]", exchangeIndex, importWorkflowStep);
		workflowService.notifyInProgress(importWorkflowStep);

		// Save own copy of import file to avoid it being deleted by Spring too early.
		final Path importTempPath = createTemporaryImport(zip);
		LOGGER.debug("Temporary import file created. [exchangeIndex: {}, workflowStep: {}, importTempPath: {}]", exchangeIndex, importWorkflowStep,
				importTempPath);

		CompletableFuture.runAsync(() -> importExportService.importElectionEventData(exchangeIndex, importTempPath), executorService)
				.whenComplete((unused, throwable) -> {
					deleteTemporaryImport(importTempPath);

					if (throwable == null) {
						workflowService.notifyComplete(importWorkflowStep);
						LOGGER.info("SDM data successfully imported. [exchangeIndex: {}, workflowStep: {}]", exchangeIndex, importWorkflowStep);
					} else {
						final WorkflowExceptionCode exceptionCode = workflowExceptionHandler.handleException(importWorkflowStep, throwable);
						workflowService.notifyError(importWorkflowStep, exceptionCode);
						LOGGER.error("SDM data import failed. [exchangeIndex: {}, workflowStep: {}]", exchangeIndex, importWorkflowStep, throwable);
					}
				});
	}

	public ExportInfo getExportInfo(final String electionEventId, final int exchangeIndex) {
		return new ExportInfo(pathResolver.resolveOutputPath().toString(),
				importExportService.getExportFilename(electionEventId, exchangeIndex, DATE_TIME_FORMAT_PATTERN));
	}

	private Path createTemporaryImport(final MultipartFile zip) {
		Path importTempPath = null;
		try {
			importTempPath = Files.createTempFile(null, null);
			zip.transferTo(importTempPath);
		} catch (final IOException e) {
			if (importTempPath != null) {
				deleteTemporaryImport(importTempPath);
			}
			throw new UncheckedIOException("Failed to create temporary import file.", e);
		}

		return importTempPath;
	}

	private void deleteTemporaryImport(final Path importTempPath) {
		try {
			Files.deleteIfExists(importTempPath);
		} catch (final IOException e) {
			throw new UncheckedIOException("Failed to delete temporary import file.", e);
		}
	}

}
