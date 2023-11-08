/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

import static ch.post.it.evoting.domain.SharedQueue.CONTROL_COMPONENT;
import static ch.post.it.evoting.domain.SharedQueue.CREATE_LCC_SHARE_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.CREATE_LCC_SHARE_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.EXCEPTIONS_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.MIX_DEC_ONLINE_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.MIX_DEC_ONLINE_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.PARTIAL_DECRYPT_PCC_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN;
import static ch.post.it.evoting.domain.SharedQueue.VOTING_SERVER;
import static java.time.temporal.ChronoUnit.SECONDS;

import java.time.Duration;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.containers.wait.strategy.Wait;

@SpringBootTest(properties = { "application.bootstrap.enabled=true" })
@ContextConfiguration(initializers = TestKeyStoreInitializer.class)
@ActiveProfiles("test")
public abstract class MessageBrokerIntegrationTestBase {

	public static final String CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_1 = CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN + "1";
	public static final String CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_1 = CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN + "1";
	public static final String VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_1 = VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN + "1";
	public static final String VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_1 = VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN + "1";
	public static final String CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_2 = CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN + "2";
	public static final String CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_2 = CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN + "2";
	public static final String VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_2 = VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN + "2";
	public static final String VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_2 = VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN + "2";
	public static final String CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_3 = CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN + "3";
	public static final String CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_3 = CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN + "3";
	public static final String VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_3 = VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN + "3";
	public static final String VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_3 = VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN + "3";
	public static final String CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_4 = CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN + "4";
	public static final String CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_4 = CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN + "4";
	public static final String VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_4 = VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN + "4";
	public static final String VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_4 = VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN + "4";
	protected static final String RABBITMQ_EXCHANGE = "evoting-exchange";
	protected static final String PARTIAL_DECRYPT_REQUEST_ROUTING_KEY = PARTIAL_DECRYPT_PCC_REQUEST_PATTERN + "1";
	protected static final String PARTIAL_DECRYPT_RESPONSE_ROUTING_KEY = PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN + "1";
	protected static final String MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_1 = MIX_DEC_ONLINE_REQUEST_PATTERN + "1";
	protected static final String MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_1 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "1";
	protected static final String MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_2 = MIX_DEC_ONLINE_REQUEST_PATTERN + "2";
	protected static final String MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_2 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "2";
	protected static final String MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_3 = MIX_DEC_ONLINE_REQUEST_PATTERN + "3";
	protected static final String MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_3 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "3";
	protected static final String MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_4 = MIX_DEC_ONLINE_REQUEST_PATTERN + "4";
	protected static final String MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_4 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "4";
	protected static final String DESTINATION_TYPE = "queue";
	protected static final String PARTIAL_DECRYPT_REQUEST_QUEUE_1 = PARTIAL_DECRYPT_PCC_REQUEST_PATTERN + "1";
	protected static final String PARTIAL_DECRYPT_RESPONSE_QUEUE_1 = PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN + "1";
	protected static final String PARTIAL_DECRYPT_REQUEST_QUEUE_2 = PARTIAL_DECRYPT_PCC_REQUEST_PATTERN + "2";
	protected static final String PARTIAL_DECRYPT_RESPONSE_QUEUE_2 = PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN + "2";
	protected static final String PARTIAL_DECRYPT_REQUEST_QUEUE_3 = PARTIAL_DECRYPT_PCC_REQUEST_PATTERN + "3";
	protected static final String PARTIAL_DECRYPT_RESPONSE_QUEUE_3 = PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN + "3";
	protected static final String PARTIAL_DECRYPT_REQUEST_QUEUE_4 = PARTIAL_DECRYPT_PCC_REQUEST_PATTERN + "4";
	protected static final String PARTIAL_DECRYPT_RESPONSE_QUEUE_4 = PARTIAL_DECRYPT_PCC_RESPONSE_PATTERN + "4";
	protected static final String CREATE_LCC_REQUEST_QUEUE_1 = CREATE_LCC_SHARE_REQUEST_PATTERN + "1";
	protected static final String CREATE_LCC_RESPONSE_QUEUE_1 = CREATE_LCC_SHARE_RESPONSE_PATTERN + "1";
	protected static final String CREATE_LCC_REQUEST_QUEUE_2 = CREATE_LCC_SHARE_REQUEST_PATTERN + "2";
	protected static final String CREATE_LCC_RESPONSE_QUEUE_2 = CREATE_LCC_SHARE_RESPONSE_PATTERN + "2";
	protected static final String CREATE_LCC_REQUEST_QUEUE_3 = CREATE_LCC_SHARE_REQUEST_PATTERN + "3";
	protected static final String CREATE_LCC_RESPONSE_QUEUE_3 = CREATE_LCC_SHARE_RESPONSE_PATTERN + "3";
	protected static final String CREATE_LCC_REQUEST_QUEUE_4 = CREATE_LCC_SHARE_REQUEST_PATTERN + "4";
	protected static final String CREATE_LCC_RESPONSE_QUEUE_4 = CREATE_LCC_SHARE_RESPONSE_PATTERN + "4";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_1 = SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "1";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_1 = SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "1";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_2 = SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "2";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_2 = SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "2";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_3 = SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "3";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_3 = SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "3";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_4 = SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "4";
	protected static final String SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_4 = SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "4";
	protected static final String MIX_DEC_ONLINE_REQUEST_QUEUE_1 = MIX_DEC_ONLINE_REQUEST_PATTERN + "1";
	protected static final String MIX_DEC_ONLINE_RESPONSE_QUEUE_1 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "1";
	protected static final String MIX_DEC_ONLINE_REQUEST_QUEUE_2 = MIX_DEC_ONLINE_REQUEST_PATTERN + "2";
	protected static final String MIX_DEC_ONLINE_RESPONSE_QUEUE_2 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "2";
	protected static final String MIX_DEC_ONLINE_REQUEST_QUEUE_3 = MIX_DEC_ONLINE_REQUEST_PATTERN + "3";
	protected static final String MIX_DEC_ONLINE_RESPONSE_QUEUE_3 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "3";
	protected static final String MIX_DEC_ONLINE_REQUEST_QUEUE_4 = MIX_DEC_ONLINE_REQUEST_PATTERN + "4";
	protected static final String MIX_DEC_ONLINE_RESPONSE_QUEUE_4 = MIX_DEC_ONLINE_RESPONSE_PATTERN + "4";
	protected static final String EXCEPTIONS_QUEUE_1 = EXCEPTIONS_PATTERN + "1";
	protected static final String EXCEPTIONS_QUEUE_2 = EXCEPTIONS_PATTERN + "2";
	protected static final String EXCEPTIONS_QUEUE_3 = EXCEPTIONS_PATTERN + "3";
	protected static final String EXCEPTIONS_QUEUE_4 = EXCEPTIONS_PATTERN + "4";
	protected static final String VOTING_SERVER_QUEUE = VOTING_SERVER;
	protected static final String CONTROL_COMPONENT_QUEUE_1 = CONTROL_COMPONENT + "1";
	protected static final String CONTROL_COMPONENT_QUEUE_2 = CONTROL_COMPONENT + "2";
	protected static final String CONTROL_COMPONENT_QUEUE_3 = CONTROL_COMPONENT + "3";
	protected static final String CONTROL_COMPONENT_QUEUE_4 = CONTROL_COMPONENT + "4";

	// These must match the ids in the test jsons.
	protected static final String ELECTION_EVENT_ID = "e3e3c2fd8a16489291c5c24e7b74b26e";

	protected static final RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3.12.1-management")
			.withNetworkAliases("bridge")
			.withExposedPorts(5672, 15672)
			.withStartupTimeout(Duration.of(240, SECONDS))
			.withQueue(PARTIAL_DECRYPT_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(PARTIAL_DECRYPT_RESPONSE_QUEUE_4, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(CREATE_LCC_RESPONSE_QUEUE_4, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_4, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(MIX_DEC_ONLINE_RESPONSE_QUEUE_4, false, true, new HashMap<>())
			.withQueue(EXCEPTIONS_QUEUE_1, false, true, new HashMap<>())
			.withQueue(EXCEPTIONS_QUEUE_2, false, true, new HashMap<>())
			.withQueue(EXCEPTIONS_QUEUE_3, false, true, new HashMap<>())
			.withQueue(EXCEPTIONS_QUEUE_4, false, true, new HashMap<>())

			.withQueue(CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_4, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_1, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_2, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_3, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_4, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_1, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_2, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_3, false, true, new HashMap<>())
			.withQueue(VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_4, false, true, new HashMap<>())

			.withQueue(VOTING_SERVER_QUEUE, false, true, new HashMap<>())

			.withQueue(CONTROL_COMPONENT_QUEUE_1, false, true, new HashMap<>())
			.withQueue(CONTROL_COMPONENT_QUEUE_2, false, true, new HashMap<>())
			.withQueue(CONTROL_COMPONENT_QUEUE_3, false, true, new HashMap<>())
			.withQueue(CONTROL_COMPONENT_QUEUE_4, false, true, new HashMap<>())

			.withExchange(RABBITMQ_EXCHANGE, "direct", false, false, true, new HashMap<>())

			.withBinding(RABBITMQ_EXCHANGE, PARTIAL_DECRYPT_REQUEST_QUEUE_1, new HashMap<>(), PARTIAL_DECRYPT_REQUEST_ROUTING_KEY, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, PARTIAL_DECRYPT_RESPONSE_QUEUE_1, new HashMap<>(), PARTIAL_DECRYPT_RESPONSE_ROUTING_KEY, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_1, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "1", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_1, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "1", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_2, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "2", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_2, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "2", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_3, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "3", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_3, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "3", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_QUEUE_4, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_REQUEST_PATTERN + "4", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_QUEUE_4, new HashMap<>(),
					SETUP_COMPONENT_PUBLIC_KEYS_RESPONSE_PATTERN + "4", DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_REQUEST_QUEUE_1, new HashMap<>(),
					MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_1, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_RESPONSE_QUEUE_1, new HashMap<>(),
					MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_1, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_REQUEST_QUEUE_2, new HashMap<>(),
					MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_2, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_RESPONSE_QUEUE_2, new HashMap<>(),
					MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_2, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_REQUEST_QUEUE_3, new HashMap<>(),
					MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_3, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_RESPONSE_QUEUE_3, new HashMap<>(),
					MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_3, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_REQUEST_QUEUE_4, new HashMap<>(),
					MIX_DEC_ONLINE_REQUEST_ROUTING_KEY_4, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, MIX_DEC_ONLINE_RESPONSE_QUEUE_4, new HashMap<>(),
					MIX_DEC_ONLINE_RESPONSE_ROUTING_KEY_4, DESTINATION_TYPE)

			.withBinding(RABBITMQ_EXCHANGE, EXCEPTIONS_QUEUE_1, new HashMap<>(), EXCEPTIONS_QUEUE_1, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, EXCEPTIONS_QUEUE_2, new HashMap<>(), EXCEPTIONS_QUEUE_2, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, EXCEPTIONS_QUEUE_3, new HashMap<>(), EXCEPTIONS_QUEUE_3, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, EXCEPTIONS_QUEUE_4, new HashMap<>(), EXCEPTIONS_QUEUE_4, DESTINATION_TYPE)

			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_1, new HashMap<>(), CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_1,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_2, new HashMap<>(), CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_2,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_3, new HashMap<>(), CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_3,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_4, new HashMap<>(), CREATE_LVCC_SHARE_HASH_REQUEST_QUEUE_4,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_1, new HashMap<>(), CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_1,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_2, new HashMap<>(), CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_2,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_3, new HashMap<>(), CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_3,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_4, new HashMap<>(), CREATE_LVCC_SHARE_HASH_RESPONSE_QUEUE_4,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_1, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_1,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_2, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_2,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_3, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_3,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_4, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_REQUEST_QUEUE_4,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_1, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_1,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_2, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_2,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_3, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_3,
					DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_4, new HashMap<>(), VERIFY_LVCC_SHARE_HASH_RESPONSE_QUEUE_4,
					DESTINATION_TYPE)

			.withBinding(RABBITMQ_EXCHANGE, CREATE_LCC_REQUEST_QUEUE_1, new HashMap<>(), CREATE_LCC_REQUEST_QUEUE_1, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CREATE_LCC_RESPONSE_QUEUE_1, new HashMap<>(), CREATE_LCC_RESPONSE_QUEUE_1, DESTINATION_TYPE)

			.withBinding(RABBITMQ_EXCHANGE, VOTING_SERVER_QUEUE, new HashMap<>(), VOTING_SERVER_QUEUE, DESTINATION_TYPE)

			.withBinding(RABBITMQ_EXCHANGE, CONTROL_COMPONENT_QUEUE_1, new HashMap<>(), CONTROL_COMPONENT_QUEUE_1, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CONTROL_COMPONENT_QUEUE_2, new HashMap<>(), CONTROL_COMPONENT_QUEUE_2, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CONTROL_COMPONENT_QUEUE_3, new HashMap<>(), CONTROL_COMPONENT_QUEUE_3, DESTINATION_TYPE)
			.withBinding(RABBITMQ_EXCHANGE, CONTROL_COMPONENT_QUEUE_4, new HashMap<>(), CONTROL_COMPONENT_QUEUE_4, DESTINATION_TYPE)

			.withUser("user", "password")
			.waitingFor(Wait.forListeningPort());

	@DynamicPropertySource
	static void setup(final DynamicPropertyRegistry registry) {
		registry.add("spring.rabbitmq.host=", rabbit::getHost);
		registry.add("spring.rabbitmq.port=", () -> rabbit.getMappedPort(5672));
	}

	@BeforeAll
	static void setUpAll() {
		rabbit.start();
	}

}
