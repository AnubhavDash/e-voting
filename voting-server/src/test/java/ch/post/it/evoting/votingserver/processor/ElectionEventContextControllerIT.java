/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTableUtils.genPrimesMappingTable;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import java.security.SignatureException;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.cryptoprimitives.test.tools.TestGroupSetup;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEventContext;
import ch.post.it.evoting.evotinglibraries.domain.election.PrimesMappingTable;
import ch.post.it.evoting.evotinglibraries.domain.election.VerificationCardSetContext;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

@WebFluxTest(ElectionEventContextController.class)
class ElectionEventContextControllerIT extends TestGroupSetup {

	private static final Random random = RandomFactory.createRandom();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();
	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
	private static final int DESIRED_NUMBER_OF_PRIMES = 9;
	private String electionEventId;
	private ElectionEventContextPayload electionEventContextPayload;
	@Autowired
	private WebTestClient webTestClient;

	@MockBean
	private ElectionEventService electionEventService;

	@MockBean
	private SignatureKeystore<Alias> signatureKeystore;

	@MockBean
	private ElectionEventContextService electionEventContextService;

	@BeforeEach
	void setup() {
		reset(electionEventService, signatureKeystore, electionEventContextService);

		electionEventId = random.genRandomString(ID_LENGTH, base16Alphabet);
		electionEventContextPayload = createElectionEventContextPayload();
	}

	@Test
	@DisplayName("returns 200 with correct response body")
	void happyPath() throws Exception {
		assertDoesNotThrow(() -> electionEventContextService.saveElectionEventContext(electionEventContextPayload));

		when(electionEventService.save(electionEventId, gqGroup)).thenReturn(new ElectionEventEntity(electionEventId, gqGroup));

		when(signatureKeystore.verifySignature(any(), any(), any(), any())).thenReturn(true);

		final String targetUrl = String.format("/api/v1/processor/configuration/electioncontext/electionevent/%s", electionEventId);

		// Request payload.
		final byte[] electionEventContextPayloadBytes = objectMapper.writeValueAsBytes(electionEventContextPayload);

		webTestClient.post().uri(targetUrl)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(electionEventContextPayloadBytes)
				.exchange()
				.expectStatus().isOk();
	}

	@Test
	@DisplayName("returns 412 when invalid signature")
	void invalidSignature() throws Exception {
		assertDoesNotThrow(() -> electionEventContextService.saveElectionEventContext(electionEventContextPayload));

		when(electionEventService.save(electionEventId, gqGroup)).thenReturn(new ElectionEventEntity(electionEventId, gqGroup));

		doThrow(new SignatureException()).when(signatureKeystore).verifySignature(any(), any(), any(), any());

		final String targetUrl = String.format("/api/v1/processor/configuration/electioncontext/electionevent/%s", electionEventId);

		// Request payload.
		final byte[] electionEventContextPayloadBytes = objectMapper.writeValueAsBytes(electionEventContextPayload);

		webTestClient.post().uri(targetUrl)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(electionEventContextPayloadBytes)
				.exchange()
				.expectStatus().isEqualTo(HttpStatus.PRECONDITION_FAILED.value());
	}

	private ElectionEventContextPayload createElectionEventContextPayload() {
		final LocalDateTime startTime = LocalDateTime.now();
		final LocalDateTime endTime = startTime.plusWeeks(4);

		final GqGroup largeGqGroup = GroupTestData.getLargeGqGroup();

		final GroupVector<PrimeGqElement, GqGroup> smallPrimeGroupMembers = PrimeGqElement.PrimeGqElementFactory.getSmallPrimeGroupMembers(
				largeGqGroup,
				DESIRED_NUMBER_OF_PRIMES);

		final PrimesMappingTable primesMappingTable = genPrimesMappingTable(smallPrimeGroupMembers);
		final GroupVector<PrimeGqElement, GqGroup> listOfWriteInOptions = PrimeGqElement.PrimeGqElementFactory.getSmallPrimeGroupMembers(
				largeGqGroup, 1);

		final VerificationCardSetContext verificationCardSetContext = new VerificationCardSetContext.Builder()
				.setVerificationCardSetId(random.genRandomString(ID_LENGTH, base16Alphabet))
				.setVerificationCardSetAlias("vcs_516e2551-ee42-3401-9988-7dfebd0ac0c0")
				.setVerificationCardSetDescription("vcs_516e2551-ee42-3401-9988-7dfebd0ac0c0")
				.setBallotBoxId(random.genRandomString(ID_LENGTH, base16Alphabet))
				.setBallotBoxStartTime(startTime)
				.setBallotBoxFinishTime(endTime)
				.setTestBallotBox(true)
				.setNumberOfVotingCards(1)
				.setGracePeriod(900)
				.setPrimesMappingTable(primesMappingTable)
				.setListOfWriteInOptions(listOfWriteInOptions)
				.build();
		final ElectionEventContext electionEventContext = new ElectionEventContext(electionEventId, "Post_E2E_DEV", "Urnengang Template",
				List.of(verificationCardSetContext), startTime, endTime);

		return new ElectionEventContextPayload(largeGqGroup, electionEventContext, new CryptoPrimitivesSignature(new byte[] { 0, 1, 2 }));
	}

	@TestConfiguration
	static class Configuration {

		@Bean
		ObjectMapper electionEventContextControllerITObjectMapper() {
			return DomainObjectMapper.getNewInstance();
		}
	}

}
