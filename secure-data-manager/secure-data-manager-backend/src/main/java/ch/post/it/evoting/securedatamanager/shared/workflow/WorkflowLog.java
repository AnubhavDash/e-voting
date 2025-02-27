/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.workflow;

import java.time.Instant;

public record WorkflowLog(String id, String workflowStep, String status, String contextId, String exceptionCode, Instant timestamp) {
}