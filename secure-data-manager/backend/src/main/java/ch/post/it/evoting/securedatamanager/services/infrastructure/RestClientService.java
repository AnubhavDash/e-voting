/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.infrastructure;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;

import okhttp3.OkHttpClient;
import okhttp3.OkHttpClient.Builder;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;
import retrofit2.Converter.Factory;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava.RxJavaCallAdapterFactory;
import retrofit2.converter.jackson.JacksonConverterFactory;

/**
 * Singleton class to centralize the creation of Pooled Rest client. This class is prepared for SSL calls.
 */
public class RestClientService {

	private static final Logger LOG = LoggerFactory.getLogger(RestClientService.class);
	private static RestClientService instance = null;
	private static InfrastructureConfig infrastructureConfig;

	private RestClientService() {
	}

	/**
	 * Returns a singleton instance of this class.
	 */
	public static RestClientService getInstance() {
		if (instance == null) {

			infrastructureConfig = InfrastructureConfig.getInstance();

			instance = new RestClientService();

			LOG.debug("New RestClientService has been created.");
		}
		return instance;
	}

	public Retrofit getRestClientWithJacksonConverter(final String url) {
		LOG.debug("A new RestClient has been created.");
		final OkHttpClient restClient = new OkHttpClient();

		LOG.debug("A non SSL RestClient has been served.");
		// Returns a client without SSL.
		final Builder newBuilder = restClient.newBuilder();

		// Returns a client without SSL.
		final Retrofit restAdapter = createRetrofitClient(url, newBuilder);

		LOG.debug("A non SSL RestClient has been served.");
		return restAdapter;
	}

	private Retrofit createRetrofitClient(final String url, final Builder newBuilder) {
		final HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
		logging.setLevel(Level.NONE);
		newBuilder.addInterceptor(logging);
		newBuilder.connectTimeout(infrastructureConfig.getOkHttpTimeOut(), TimeUnit.SECONDS);
		newBuilder.readTimeout(infrastructureConfig.getOkHttpTimeOut(), TimeUnit.SECONDS);
		newBuilder.writeTimeout(infrastructureConfig.getOkHttpTimeOut(), TimeUnit.SECONDS);
		String validUrl = url;
		final String retrofit2CompatibleUrlEnding = "/";
		if (!url.endsWith(retrofit2CompatibleUrlEnding)) {
			validUrl = url.concat(retrofit2CompatibleUrlEnding);
		}
		final Factory factory;
		factory = JacksonConverterFactory.create(DomainObjectMapper.getNewInstance());

		return new Retrofit.Builder().addCallAdapterFactory(RxJavaCallAdapterFactory.create()).addConverterFactory(factory).baseUrl(validUrl)
				.client(newBuilder.build()).build();
	}

	/**
	 * A Singleton class to deal with module configuration properties.
	 */
	public static class InfrastructureConfig {

		private static final InfrastructureConfig INSTANCE = new InfrastructureConfig();

		private final String okHttpTimeout;

		private InfrastructureConfig() {
			okHttpTimeout = System.getenv("OK_HTTP_TIMEOUT");
		}

		public static InfrastructureConfig getInstance() {
			return INSTANCE;
		}

		public long getOkHttpTimeOut() {
			return okHttpTimeout != null ? Long.parseLong(okHttpTimeout) : 60L;
		}

	}

}
