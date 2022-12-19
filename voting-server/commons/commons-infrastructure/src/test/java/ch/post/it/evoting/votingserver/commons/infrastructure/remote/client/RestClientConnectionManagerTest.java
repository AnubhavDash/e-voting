/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.commons.infrastructure.remote.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import okhttp3.ResponseBody;
import retrofit2.Response;
import retrofit2.Retrofit;

public class RestClientConnectionManagerTest {

	private static final String urlWithout_Interceptors = "/urlWithout_Interceptors";
	private static int httpPort;

	@BeforeAll
	public static void setUp() {
		setUpHttpServer();
	}

	private static int discoverFreePorts(int from, int to) throws IOException {
		int result = 0;
		ServerSocket tempServer = null;

		for (int i = from; i <= to; i++) {
			try {
				tempServer = new ServerSocket(i);
				result = tempServer.getLocalPort();
				break;

			} catch (IOException ex) {
				// try next port
			}
		}

		if (result == 0) {
			throw new IOException("no free port found");
		}

		tempServer.close();
		return result;
	}

	public static void setUpHttpServer() {
		try {

			httpPort = discoverFreePorts(50000, 60000);

			// setup the socket address
			InetSocketAddress address = new InetSocketAddress(httpPort);

			// initialise the HTTP server
			HttpServer httpServer = HttpServer.create(address, 0);
			httpServer.createContext(urlWithout_Interceptors + "/", new HandlerForUrlWithout_Interceptors());

			httpServer.setExecutor(null); // creates a default executor
			httpServer.start();

		} catch (Exception exception) {
			throw new RuntimeException("Failed to create HTTP server on free port of localhost", exception);

		}
	}

	@Test
	void testClientWithoutInterceptor() throws RetrofitException {

		String url = "http://localhost:" + httpPort + urlWithout_Interceptors;

		RestClientConnectionManager restClientConnectionManager = RestClientConnectionManager.getInstance();

		Retrofit restAdapter = restClientConnectionManager.getRestClient(url);

		RetrofitTestResponse retrofitTestResponse = restAdapter.create(RetrofitTestResponse.class);

		Response<ResponseBody> response = RetrofitConsumer.executeCall(retrofitTestResponse.getResponse());

		assertEquals(200, response.code());
	}

	public static class HandlerForUrlWithout_Interceptors implements HttpHandler {
		@Override
		public void handle(HttpExchange t) throws IOException {

			String response = "This is the response from HandlerForUrlWithout_Interceptors.";

			t.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
			t.sendResponseHeaders(200, response.length());
			OutputStream os = t.getResponseBody();
			os.write(response.getBytes(StandardCharsets.UTF_8));
			os.close();
		}
	}

}
