/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.apigateway;

import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava.RxJavaCallAdapterFactory;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Configuration
public class ApiGatewayConfig {

	@Bean
	public ObjectMapper objectMapper() {
		final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
		objectMapper.registerModule(new JavaTimeModule());
		return objectMapper;
	}

	@Bean
	public VoteVerificationClient voteVerificationClient(
			final ObjectMapper objectMapper,
			@Value("${verification.context.url}")
			final String voteVerificationUrl) {

		return getRetrofitClient(objectMapper, voteVerificationUrl).create(VoteVerificationClient.class);
	}

	@Bean
	public WebClient voteVerificationWebClient(
			@Value("${verification.context.url}")
			final String voteVerificationUrl) {
		return WebClient.create(voteVerificationUrl);
	}

	@Bean
	public VoteVerificationAdminClient voteVerificationAdminClient(
			final ObjectMapper objectMapper,
			@Value("${verification.context.url}")
			final String voteVerificationUrl) {

		return getRetrofitClient(objectMapper, voteVerificationUrl).create(VoteVerificationAdminClient.class);
	}

	@Bean
	public OrchestratorClient messageBrokerOrchestratorClient(
			final ObjectMapper objectMapper,
			@Value("${message.broker.orchestrator.context.url}")
			final String orchestratorUrl) {

		return getRetrofitClient(objectMapper, orchestratorUrl).create(OrchestratorClient.class);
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
