/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.business.configuration;

import static ch.post.it.evoting.controlcomponent.MessageConsumer.MESSAGE_TYPE;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.security.SignatureException;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.annotation.DirtiesContext;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.controlcomponent.ElectionSetupUtils;
import ch.post.it.evoting.controlcomponent.MessageBrokerIntegrationTestBase;
import ch.post.it.evoting.controlcomponent.domain.ElectionEventEntity;
import ch.post.it.evoting.controlcomponent.domain.VerificationCardSetEntity;
import ch.post.it.evoting.controlcomponent.repository.KeystoreRepository;
import ch.post.it.evoting.controlcomponent.service.ElectionContextService;
import ch.post.it.evoting.controlcomponent.service.ElectionEventService;
import ch.post.it.evoting.controlcomponent.service.VerificationCardSetService;
import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreFactory;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.domain.configuration.setupvoting.LongVoteCastReturnCodesAllowListResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.evotinglibraries.domain.common.ChannelSecurityContextData;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.election.VerificationCardSetContext;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

@DisplayName("A LongVoteCastReturnCodesAllowListProcessor consuming")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LongVoteCastReturnCodesAllowListProcessorIT extends MessageBrokerIntegrationTestBase {

	private static final Random random = RandomFactory.createRandom();
	private static final String lVCC1 = Base64.getEncoder().encodeToString(new byte[] { 5 });
	private static final String lVCC2 = Base64.getEncoder().encodeToString(new byte[] { 17 });
	private static final List<String> LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST = Arrays.asList(lVCC1, lVCC2);
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();

	private static ElectionEventContext electionEventContext;
	private static SetupComponentLVCCAllowListPayload signedSetupComponentLVCCAllowListPayload;

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private ObjectMapper objectMapper;

	@SpyBean
	private LongVoteCastReturnCodesAllowListProcessor longVoteCastReturnCodesAllowListProcessor;

	@SpyBean
	private VerificationCardSetService verificationCardSetService;

	@BeforeAll
	static void setUpAll(
			@Autowired
			final ElectionEventService electionEventService,
			@Autowired
			final VerificationCardSetService verificationCardSetService,
			@Autowired
			final KeystoreRepository repository,
			@Autowired
			final ElectionContextService electionContextService) throws SignatureException, IOException {

		final String electionEventId = random.genRandomString(ID_LENGTH, base16Alphabet);
		final GqGroup gqGroup = GroupTestData.getLargeGqGroup();

		electionEventContext = ElectionSetupUtils.genElectionEventContext(electionEventId, gqGroup, 1, 1);

		// Save election event.
		final ElectionEventEntity electionEventEntity = electionEventService.save(electionEventId, gqGroup);

		// Save verification card sets.
		final List<VerificationCardSetContext> verificationCardSetContexts = electionEventContext.verificationCardSetContexts();
		verificationCardSetContexts.forEach(verificationCardSetContext -> {
			final String verificationCardSetId = verificationCardSetContext.getVerificationCardSetId();
			final VerificationCardSetEntity verificationCardSetEntity = new VerificationCardSetEntity(verificationCardSetId, electionEventEntity);
			verificationCardSetService.save(verificationCardSetEntity);
		});

		// Save election event context.
		electionContextService.save(electionEventContext);
		final String verificationCardSetId = electionEventContext.verificationCardSetContexts().get(0).getVerificationCardSetId();

		// Request payload.
		signedSetupComponentLVCCAllowListPayload =
				new SetupComponentLVCCAllowListPayload(electionEventId, verificationCardSetId, LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST);
		final SignatureKeystore<Alias> sdmSignatureKeystoreService = SignatureKeystoreFactory.createSignatureKeystore(repository.getKeyStore(),
				"PKCS12",
				repository.getKeystorePassword(), keystore -> true, Alias.SDM_CONFIG);
		final byte[] signature = sdmSignatureKeystoreService.generateSignature(signedSetupComponentLVCCAllowListPayload,
				ChannelSecurityContextData.setupComponentLVCCAllowList(electionEventId, verificationCardSetId));
		signedSetupComponentLVCCAllowListPayload.setSignature(new CryptoPrimitivesSignature(signature));
	}

	@Test
	@DisplayName("a longVoteCastReturnCodesAllowListPayload saves the lists in the database and returns a response.")
	void request() throws IOException {
		final byte[] longVoteCastReturnCodesAllowListPayloadBytes = objectMapper.writeValueAsBytes(signedSetupComponentLVCCAllowListPayload);

		final MessageProperties messageProperties = new MessageProperties();
		final String correlationId = UUID.randomUUID().toString();
		messageProperties.setCorrelationId(correlationId);
		messageProperties.setHeader(MESSAGE_TYPE, SetupComponentLVCCAllowListPayload.class.getName());

		// Sends a request to the processor.
		final Message message = new Message(longVoteCastReturnCodesAllowListPayloadBytes, messageProperties);
		rabbitTemplate.send(RABBITMQ_EXCHANGE, CONTROL_COMPONENT_QUEUE_1, message);

		// Collects the response of the processor.
		final Message responseMessage = rabbitTemplate.receive(VOTING_SERVER_QUEUE, 5000);

		assertNotNull(responseMessage);
		assertEquals(correlationId, responseMessage.getMessageProperties().getCorrelationId());

		verify(longVoteCastReturnCodesAllowListProcessor, after(5000).times(1)).onRequest(any());

		final String verificationCardSetId = electionEventContext.verificationCardSetContexts().get(0).getVerificationCardSetId();
		assertEquals(LONG_VOTE_CAST_RETURN_CODES_ALLOW_LIST, verificationCardSetService.getLongVoteCastReturnCodesAllowList(verificationCardSetId));

		final LongVoteCastReturnCodesAllowListResponsePayload longVoteCastReturnCodesAllowListResponsePayload =
				objectMapper.readValue(responseMessage.getBody(), LongVoteCastReturnCodesAllowListResponsePayload.class);

		assertEquals(1, longVoteCastReturnCodesAllowListResponsePayload.nodeId());

		final String electionEventId = electionEventContext.electionEventId();
		assertEquals(electionEventId, longVoteCastReturnCodesAllowListResponsePayload.electionEventId());
	}

}
