/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.messagebrokerorchestrator;

import java.security.Security;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = { "ch.post.it.evoting.commandmessaging", "ch.post.it.evoting.votingserver.messagebrokerorchestrator" })
@EnableJpaRepositories(basePackages = { "ch.post.it.evoting.commandmessaging", "ch.post.it.evoting.votingserver.messagebrokerorchestrator" })
@EntityScan(basePackages = { "ch.post.it.evoting.commandmessaging", "ch.post.it.evoting.votingserver.messagebrokerorchestrator" })
public class MessageBrokerOrchestratorApplication {

	public static void main(String[] args) {
		Security.addProvider(new BouncyCastleProvider());
		SpringApplication.run(MessageBrokerOrchestratorApplication.class);
	}
}
