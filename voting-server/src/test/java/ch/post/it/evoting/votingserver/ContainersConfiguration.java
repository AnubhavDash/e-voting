/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;

import ch.post.it.evoting.domain.multitenancy.TenantConstants;

@Configuration
public class ContainersConfiguration {

	@Bean
	@ServiceConnection
	public PostgreSQLContainer<?> postgreSQLContainer(final DynamicPropertyRegistry registry) {
		try (final PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>("postgres:17.0")) {
			postgreSQLContainer.start();

			registry.add("multitenancy.tenants." + TenantConstants.TEST_TENANT_ID + ".datasource.url", postgreSQLContainer::getJdbcUrl);
			registry.add("multitenancy.tenants." + TenantConstants.TEST_TENANT_ID + ".datasource.username", postgreSQLContainer::getUsername);
			registry.add("multitenancy.tenants." + TenantConstants.TEST_TENANT_ID + ".datasource.password", postgreSQLContainer::getPassword);

			return postgreSQLContainer;
		}
	}

}
