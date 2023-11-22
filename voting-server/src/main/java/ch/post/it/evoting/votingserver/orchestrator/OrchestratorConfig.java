/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.orchestrator;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ComponentScan(value = { "ch.post.it.evoting.votingserver.orchestrator",
		"ch.post.it.evoting.commandmessaging" }, nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class)
@EntityScan(basePackages = { "ch.post.it.evoting.votingserver.orchestrator", "ch.post.it.evoting.commandmessaging" })
@EnableJpaRepositories(basePackages = { "ch.post.it.evoting.votingserver.orchestrator", "ch.post.it.evoting.commandmessaging" })
public class OrchestratorConfig {
}
