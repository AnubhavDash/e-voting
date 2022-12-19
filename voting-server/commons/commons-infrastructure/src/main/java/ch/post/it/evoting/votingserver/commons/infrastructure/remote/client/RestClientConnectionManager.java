/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.commons.infrastructure.remote.client;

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
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.converter.jackson.JacksonConverterFactory;

/**
 * Singleton class to centralize the creation of Pooled Rest client. This class is prepared for SSL calls.
 */
public class RestClientConnectionManager {

	private static final Logger LOGGER = LoggerFactory.getLogger(RestClientConnectionManager.class);

	private static RestClientConnectionManager instance = null;

	private RestClientConnectionManager() {
	}

	/**
	 * Returns a singleton instance of this class.
	 */
	public static RestClientConnectionManager getInstance() {
		if (instance == null) {

			instance = new RestClientConnectionManager();

			LOGGER.debug("New RestClientConnectionManager has been created.");
		}
		return instance;
	}

	/**
	 * Returns a HTTP Rest Client initialized with a base URL, which is ready to create a new Retrofit Service. Depending on the configured properties
	 * and url it will use SSL. It uses Retrofit connection pooling so the same client will be used for every call.
	 *
	 * @param url - the base url of the endpoint.
	 * @return a HTTP Rest Client for making rest calls to a server.
	 */
	public Retrofit getRestClient(final String url) {
		return createRestClient(url, false);
	}

	public Retrofit getRestClientWithJacksonConverter(final String url) {
		return createRestClient(url, true);
	}

	private Retrofit createRestClient(final String url, final boolean useJacksonConverter) {

		// Check if the client is already created, if not, then initialize it.

		LOGGER.debug("A new RestClient has been created.");
		final OkHttpClient restClient = new OkHttpClient();

		LOGGER.debug("A non SSL RestClient has been served.");
		// Returns a client without SSL.
		final Builder newBuilder = restClient.newBuilder();

		// Returns a client without SSL.
		final Retrofit restAdapter = createRetrofitClient(url, newBuilder, useJacksonConverter);

		LOGGER.debug("A non SSL RestClient has been served.");
		return restAdapter;
	}

	private Retrofit createRetrofitClient(final String url, final Builder newBuilder, final boolean useJacksonConverter) {
		final HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
		logging.setLevel(Level.NONE);
		newBuilder.addInterceptor(logging);
		newBuilder.connectTimeout(0, TimeUnit.SECONDS);
		newBuilder.readTimeout(0, TimeUnit.SECONDS);
		newBuilder.writeTimeout(0, TimeUnit.SECONDS);
		String validUrl = url;
		final String retrofit2CompatibleUrlEnding = "/";
		if (!url.endsWith(retrofit2CompatibleUrlEnding)) {
			validUrl = url.concat(retrofit2CompatibleUrlEnding);
		}
		final Factory factory;
		if (useJacksonConverter) {
			factory = JacksonConverterFactory.create(DomainObjectMapper.getNewInstance());
		} else {
			factory = GsonConverterFactory.create();
		}

		return new Retrofit.Builder().addCallAdapterFactory(RxJavaCallAdapterFactory.create()).addConverterFactory(factory).baseUrl(validUrl)
				.client(newBuilder.build()).build();
	}

}
