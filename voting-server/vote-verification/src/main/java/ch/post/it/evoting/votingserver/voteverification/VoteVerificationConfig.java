/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.hashing.HashFactory;
import ch.post.it.evoting.cryptoprimitives.math.Base64;
import ch.post.it.evoting.cryptoprimitives.math.BaseEncodingFactory;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreFactory;
import ch.post.it.evoting.cryptoprimitives.symmetric.Symmetric;
import ch.post.it.evoting.cryptoprimitives.symmetric.SymmetricFactory;
import ch.post.it.evoting.cryptoprimitives.utils.KeyDerivation;
import ch.post.it.evoting.cryptoprimitives.utils.KeyDerivationFactory;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava.RxJavaCallAdapterFactory;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Configuration
public class VoteVerificationConfig {

	@Bean
	public ObjectMapper objectMapper() {
		final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
		objectMapper.registerModule(new JavaTimeModule());
		return objectMapper;
	}

	@Bean
	public OrchestratorClient orchestratorClient(
			final ObjectMapper objectMapper,
			@Value("${message.broker.orchestrator.context.url}")
			final String orchestratorUrl) {

		return getRetrofitClient(objectMapper, orchestratorUrl).create(OrchestratorClient.class);
	}

	// Crypto-primitives

	@Bean
	public Hash hash() {
		return HashFactory.createHash();
	}

	@Bean
	public KeyDerivation keyDerivation() {
		return KeyDerivationFactory.createKeyDerivation();
	}

	@Bean
	public Base64 base64() {
		return BaseEncodingFactory.createBase64();
	}

	@Bean
	SignatureKeystore<Alias> keystoreService(final KeystoreRepository repository) throws IOException {
		return SignatureKeystoreFactory.createSignatureKeystore(repository.getKeyStore(), "PKCS12", repository.getKeystorePassword(),
				keystore -> KeyStoreValidator.validateKeyStore(keystore, repository.getKeystoreAlias()), repository.getKeystoreAlias());
	}

	@Bean
	public Symmetric getInstance() {
		return SymmetricFactory.createSymmetric();
	}

	private static Retrofit getRetrofitClient(final ObjectMapper objectMapper, final String url) {
		final OkHttpClient okHttpClient = new OkHttpClient();
		final OkHttpClient.Builder okHttpBuilder = okHttpClient.newBuilder();

		final HttpLoggingInterceptor httpLoggingInterceptor = new HttpLoggingInterceptor();
		httpLoggingInterceptor.setLevel(HttpLoggingInterceptor.Level.NONE);

		okHttpBuilder.addInterceptor(httpLoggingInterceptor);
		okHttpBuilder.connectTimeout(0, TimeUnit.SECONDS);
		okHttpBuilder.readTimeout(0, TimeUnit.SECONDS);
		okHttpBuilder.writeTimeout(0, TimeUnit.SECONDS);

		final JacksonConverterFactory jacksonConverterFactory = JacksonConverterFactory.create(objectMapper);

		return new Retrofit.Builder()
				.addCallAdapterFactory(RxJavaCallAdapterFactory.create())
				.addConverterFactory(jacksonConverterFactory)
				.baseUrl(url)
				.client(okHttpBuilder.build())
				.build();
	}

}
