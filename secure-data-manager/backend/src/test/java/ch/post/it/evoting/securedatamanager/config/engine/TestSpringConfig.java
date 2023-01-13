/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.config.engine;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ch.post.it.evoting.cryptolib.api.primitives.PrimitivesServiceAPI;
import ch.post.it.evoting.cryptolib.api.symmetric.SymmetricServiceAPI;
import ch.post.it.evoting.cryptolib.primitives.service.PrimitivesService;
import ch.post.it.evoting.cryptolib.symmetric.service.SymmetricService;

@Configuration
public class TestSpringConfig {

	@Bean
	SymmetricServiceAPI symmetricServiceAPI() {
		return new SymmetricService();
	}

	@Bean
	PrimitivesServiceAPI primitivesServiceAPI() {
		return new PrimitivesService();
	}
}
