/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */

package ch.post.it.evoting.securedatamanager.services.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Stream;

import javax.json.Json;
import javax.json.JsonObject;
import javax.json.JsonReader;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.election.Ballot;
import ch.post.it.evoting.cryptoprimitives.domain.election.ElectionOption;
import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.EncryptionParametersPayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;
import ch.post.it.evoting.securedatamanager.EncryptionParametersPayloadFileRepository;
import ch.post.it.evoting.securedatamanager.EncryptionParametersPayloadService;
import ch.post.it.evoting.securedatamanager.commons.Constants;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.infrastructure.PathResolver;

import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

@ExtendWith({ SystemStubsExtension.class })
class BallotOptionsRepresentationServiceTest {

	private static final String encryptionParametersPayload_JSON = """
			{
			  "encryptionGroup":{
			    "p":"0xB2F0121AC713DB1B5092076B75DF24B7FE56FCDADB13F47CA6E14372B205CE29EE4D78A22EDA530D806B8458DCB97161DE54C6A05784862B721A86E385D5B55D2B727B202309952F799A61FEECD336CB51497414F75AFC73FCF31CB96739FD7DD6319A0B074F806BE39D1197950C878A0B1D3E59896875A1F93417AD2C3DF8E658613571621D82555C2005AC20B45FB0E6C7BE299CC4C2F4D086A45AB4AB44F5EDAC91D09D90E1B846B6A844FA4860360FFDCA3D0FB7AF90A7FCAE8833AE13E56E4DE6EDA4DB96E1CE60D36A7AB36AA6888FEAFB92C12A9752AC9AE9C2813943D2D1570FA76BD3D81F29FEDB1CB138CC21E7AD35D0E4241F7244BD90A21353FF",
			    "q":"0x5978090D6389ED8DA84903B5BAEF925BFF2B7E6D6D89FA3E5370A1B95902E714F726BC51176D2986C035C22C6E5CB8B0EF2A63502BC24315B90D4371C2EADAAE95B93D901184CA97BCCD30FF76699B65A8A4BA0A7BAD7E39FE798E5CB39CFEBEEB18CD0583A7C035F1CE88CBCA8643C5058E9F2CC4B43AD0FC9A0BD6961EFC732C309AB8B10EC12AAE1002D6105A2FD87363DF14CE62617A6843522D5A55A27AF6D648E84EC870DC235B54227D24301B07FEE51E87DBD7C853FE574419D709F2B726F376D26DCB70E73069B53D59B5534447F57DC960954BA9564D74E1409CA1E968AB87D3B5E9EC0F94FF6D8E589C6610F3D69AE872120FB9225EC85109A9FF",
			    "g":"0x2"
			  },
			  "seed":"215",
			  "smallPrimes":[5, 7, 11, 19, 23, 29, 31, 37, 41, 47, 53, 83, 89, 101, 109, 131, 139, 149, 151, 167, 179, 181, 193, 199, 211, 229, 233, 251, 269, 281, 293, 307, 313, 317, 347, 359, 367, 379, 383, 401, 409, 419, 431, 443, 449, 457, 463, 467, 487, 499, 509, 521, 547, 563, 569, 593, 599, 617, 631, 641, 647, 659, 683, 691, 719, 727, 739, 743, 761, 769, 787, 797, 809, 821, 827, 829, 839, 853, 857, 859, 877, 881, 887, 937, 941, 971, 977, 1009, 1013, 1033, 1061, 1087, 1091, 1093, 1097, 1123, 1187, 1231, 1237, 1249, 1259, 1277, 1279, 1289, 1297, 1301, 1367, 1399, 1433, 1451, 1453, 1483, 1489, 1553, 1571, 1579, 1583, 1601, 1609, 1613, 1621, 1637, 1693, 1697, 1699, 1709, 1723, 1733, 1753, 1759, 1789, 1811, 1823, 1861, 1867, 1871, 1873, 1879, 1889, 1901, 1907, 1913, 1949, 1979, 1993, 1997, 2027, 2029, 2069, 2081, 2083, 2099, 2111, 2143, 2153, 2213, 2237, 2239, 2243, 2273, 2281, 2293, 2297, 2309, 2333, 2339, 2341, 2351, 2357, 2383, 2389, 2417, 2441, 2521, 2531, 2539, 2543, 2549, 2551, 2579, 2617, 2621, 2633, 2659, 2671, 2683, 2687, 2689, 2707, 2729, 2753, 2777, 2791, 2801, 2803, 2819, 2833, 2837, 2851, 2879, 2887, 2903, 2909, 2917, 2927, 2969, 2971, 2999, 3001, 3023, 3061, 3089, 3119, 3121, 3167, 3169, 3203, 3217, 3221, 3251, 3271, 3299, 3331, 3343, 3347, 3361, 3371, 3389, 3391, 3407, 3433, 3449, 3457, 3463, 3469, 3499, 3517, 3527, 3533, 3539, 3541, 3547, 3571, 3581, 3613, 3617, 3631, 3637, 3643, 3659, 3671, 3673, 3709, 3719, 3739, 3767, 3793, 3803, 3833, 3853, 3863, 3877, 3881, 3889, 3911, 3917, 3929, 3931, 3947, 3989, 4003, 4007, 4019, 4021, 4027, 4051, 4057, 4073, 4091, 4093, 4111, 4127, 4139, 4153, 4177, 4201, 4211, 4231, 4261, 4271, 4273, 4283, 4289, 4327, 4337, 4339, 4363, 4391, 4421, 4423, 4441, 4451, 4457, 4483, 4519, 4523, 4549, 4561, 4591, 4597, 4637, 4663, 4673, 4679, 4703, 4721, 4723, 4733, 4751, 4759, 4783, 4787, 4789, 4793, 4799, 4813, 4817, 4871, 4877, 4889, 4903, 4931, 4933, 4937, 4951, 4957, 4969, 4987, 4993, 4999, 5003, 5009, 5077, 5113, 5119, 5153, 5209, 5233, 5237, 5279, 5281, 5297, 5351, 5413, 5417, 5443, 5471, 5477, 5479, 5501, 5503, 5531, 5573, 5639, 5641, 5657, 5683, 5693, 5701, 5711, 5737, 5749, 5783, 5801, 5807, 5813, 5827, 5849, 5861, 5869, 5897, 5923, 5927, 5939, 5953, 5987, 6007, 6011, 6029, 6043, 6067, 6079, 6113, 6121, 6133, 6163, 6173, 6197, 6199, 6203, 6211, 6221, 6247, 6263, 6271, 6277, 6287, 6299, 6301, 6323, 6329, 6337, 6343, 6361, 6367, 6373, 6379, 6397, 6427, 6449, 6469, 6491, 6529, 6547, 6551, 6553, 6569, 6581, 6607, 6637, 6653, 6659, 6679, 6691, 6703, 6733, 6737, 6793, 6803, 6823, 6841, 6857, 6863, 6869, 6883, 6899, 6907, 6917, 6947, 6967, 6977, 6997, 7001, 7019, 7057, 7079, 7103, 7109, 7121, 7129, 7159, 7187, 7207, 7211, 7213, 7229, 7237, 7243, 7247, 7309, 7351, 7411, 7457, 7481, 7487, 7507, 7523, 7537, 7541, 7547, 7573, 7583, 7589, 7603, 7621, 7727, 7741, 7757, 7759, 7823, 7841, 7853, 7867, 7873, 7877, 7907, 7927, 7937, 7963, 7993],
			  "signature":{
			  	"signatureContents":"c2lnbmF0dXJl"
			  }
			}
			""";
	private static final String electionEventId = "2b5433f66f5c3d29230e3f7b329c35e5";
	private static String JSON_BALLOT_1;
	private static String JSON_BALLOT_2;
	@SystemStub
	private static EnvironmentVariables environmentVariables;
	private static PathResolver pathResolver;
	private static Path payloadPath;
	private static ObjectMapper objectMapper;
	private JsonObject ballotObject1;
	private JsonObject ballotObject2;
	private BallotOptionsRepresentationService ballotOptionsRepresentationService;

	@BeforeAll
	static void setAll(
			@TempDir
			final Path tempDir) throws IOException {

		pathResolver = new PathResolver(tempDir.toString());

		final Path basePath = tempDir.resolve(Constants.CONFIG_FILES_BASE_DIR)
				.resolve(electionEventId)
				.resolve(Constants.CONFIG_DIR_NAME_CUSTOMER)
				.resolve(Constants.CONFIG_DIR_NAME_INPUT);

		payloadPath = basePath.resolve(Constants.CONFIG_FILE_NAME_ENCRYPTION_PARAMETERS_PAYLOAD_JSON);
		objectMapper = DomainObjectMapper.getNewInstance();

		Files.createDirectories(basePath);

		final ClassLoader classLoader = BallotOptionsRepresentationServiceTest.class.getClassLoader();
		JSON_BALLOT_1 = IOUtils.toString(Objects.requireNonNull(classLoader.getResource("ballot.json")).openStream(),
						StandardCharsets.UTF_8)
				.replaceAll("(\"representation\": \"\\d+\")", "\"representation\": \"1\"");

		JSON_BALLOT_2 = IOUtils.toString(Objects.requireNonNull(classLoader.getResource("ballot2.json")).openStream(),
						StandardCharsets.UTF_8)
				.replaceAll("(\"representation\": \"\\d+\")", "\"representation\": \"1\"");
	}

	@BeforeEach
	void setup() throws IOException {
		try (final JsonReader jsonReader = Json.createReader(new StringReader(JSON_BALLOT_1))) {

			ballotObject1 = jsonReader.readObject();
		}
		try (final JsonReader jsonReader = Json.createReader(new StringReader(JSON_BALLOT_2))) {

			ballotObject2 = jsonReader.readObject();
		}

		Files.deleteIfExists(payloadPath);
		Files.writeString(payloadPath, encryptionParametersPayload_JSON);

		final EncryptionParametersPayloadFileRepository encryptionParametersPayloadFileRepository = new EncryptionParametersPayloadFileRepository(
				pathResolver, objectMapper);
		final EncryptionParametersPayloadService encryptionParametersPayloadService = new EncryptionParametersPayloadService(
				encryptionParametersPayloadFileRepository);

		ballotOptionsRepresentationService = new BallotOptionsRepresentationService(encryptionParametersPayloadService,
				objectMapper);
	}

	@Test
	void happyPathForOneBallot() {
		environmentVariables.set("SECURITY_LEVEL", null);

		final Ballot ballot = toBallot(ballotObject1);
		final Map<String, String> mapRepresentation = new TreeMap<>();

		// Extract original representation values of ballot1
		ballot.getOrderedElectionOptions().forEach(option -> mapRepresentation.put(option.getId(), option.getRepresentation()));

		final JsonObject updatedBallotObject = ballotOptionsRepresentationService.updateOptionsRepresentation(electionEventId, ballotObject1);

		assertNotNull(updatedBallotObject);

		final Ballot updatedBallot = toBallot(updatedBallotObject);

		assertTrue(optionStream(updatedBallot).noneMatch(option -> option.getRepresentation().equals(mapRepresentation.get(option.getId()))),
				"Not all representation of ballot have been set.");

		final List<Long> representationValues = optionStream(updatedBallot)
				.map(ElectionOption::getRepresentation)
				.map(Long::valueOf)
				.toList();

		assertEquals(representationValues, representationValues.stream().sorted(Comparator.comparing(Long::valueOf)).toList(),
				"The representation values are not ascending.");
	}

	@Test
	void happyPathWithTwoBallots() throws ResourceNotFoundException {
		environmentVariables.set("SECURITY_LEVEL", null);
		final Map<String, String> mapRepresentation = new TreeMap<>();

		final Ballot ballot1 = toBallot(ballotObject1);

		// Extract original representation values of ballot1
		ballot1.getOrderedElectionOptions().forEach(option -> mapRepresentation.put(option.getId(), option.getRepresentation()));

		// Update the representations of ballot1
		final JsonObject updatedBallotObject1 = ballotOptionsRepresentationService.updateOptionsRepresentation(electionEventId, ballotObject1);
		final Ballot updatedBallot1 = toBallot(updatedBallotObject1);

		// Check that all representation of ballot1 have been set
		assertTrue(optionStream(updatedBallot1).noneMatch(option -> option.getRepresentation().equals(mapRepresentation.get(option.getId()))),
				"Not all representation of ballot1 have been set.");

		// Check that the representation in ballot1 are in ascending order
		final List<Long> ballot1RepresentationValues = optionStream(updatedBallot1)
				.map(ElectionOption::getRepresentation)
				.map(Long::valueOf)
				.toList();

		assertEquals(ballot1RepresentationValues, ballot1RepresentationValues.stream().sorted(Comparator.comparing(Long::valueOf)).toList(),
				"The representation in ballot1 values are not in ascending order.");

		// Get higher representation value of ballot1
		final long greaterRepresentationId = Long.parseLong(optionStream(updatedBallot1)
				.map(ElectionOption::getRepresentation)
				.max(Comparator.comparingLong(Long::valueOf))
				.orElseThrow());

		final Ballot ballot2 = toBallot(ballotObject2);

		// Extract ID of the options that are in both ballots
		final List<String> commonOptionIds = optionStream(ballot2)
				.map(ElectionOption::getId)
				.filter(mapRepresentation::containsKey)
				.toList();

		// Extract original representation values of ballot2 (but not in ballot1)
		optionStream(ballot2)
				.filter(option -> !commonOptionIds.contains(option.getId()))
				.forEach(option -> mapRepresentation.put(option.getId(), option.getRepresentation()));

		// Update the representations of ballot2
		final JsonObject updatedBallotObject2 = ballotOptionsRepresentationService.updateOptionsRepresentation(electionEventId, ballotObject2);
		final Ballot updatedBallot2 = toBallot(updatedBallotObject2);

		// Check that all representation of ballot2 have been set
		assertTrue(optionStream(updatedBallot2)
						.noneMatch(option -> option.getRepresentation().equals(mapRepresentation.get(option.getId()))),
				"Not all representation of ballot2 have been set.");

		// Check that the representation in ballot2 are in ascending order
		final List<Long> ballot2RepresentationValues = optionStream(updatedBallot2)
				.filter(option -> !commonOptionIds.contains(option.getId()))
				.map(ElectionOption::getRepresentation)
				.map(Long::valueOf)
				.toList();

		assertEquals(ballot2RepresentationValues, ballot2RepresentationValues.stream().sorted(Comparator.comparing(Long::valueOf)).toList(),
				"The representation in ballot2 values are not in ascending order.");

		// Check that all representation of ballot2 have higher values than in ballot1
		assertTrue(optionStream(updatedBallot2)
						.filter(option -> !commonOptionIds.contains(option.getId()))
						.map(ElectionOption::getRepresentation)
						.map(Long::parseLong)
						.allMatch(representation -> representation > greaterRepresentationId),
				String.format("Representation of Ballot2 must be greater than Ballot1 higher value (except for id=%s)", commonOptionIds));
	}

	private Stream<ElectionOption> optionStream(final Ballot ballot) {
		return ballot.contests().stream().flatMap(c -> c.options().stream());
	}

	private Ballot toBallot(final JsonObject ballotObject) {
		final Ballot ballot;
		try {
			ballot = objectMapper.readValue(ballotObject.toString(), Ballot.class);
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot deserialize the ballot box json string to a valid Ballot object.", e);
		}
		return ballot;
	}

	@Test
	void moreOptionsThanPrimes() throws IOException {
		environmentVariables.set("SECURITY_LEVEL", "TESTING_ONLY");

		final GqGroup gqGroup = new GqGroup(new BigInteger("3B", 16), new BigInteger("1D", 16), new BigInteger("3", 16));
		final EncryptionParametersPayload encryptionParametersPayload = new EncryptionParametersPayload(gqGroup, "13",
				PrimeGqElement.PrimeGqElementFactory.getSmallPrimeGroupMembers(gqGroup, 7), new CryptoPrimitivesSignature(new byte[]{}));
		Files.deleteIfExists(payloadPath);
		Files.write(payloadPath, objectMapper.writeValueAsBytes(encryptionParametersPayload));

		final IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
				() -> ballotOptionsRepresentationService.updateOptionsRepresentation(electionEventId, ballotObject1));

		final String message = "The Ballot total number of options number must not be greater than the number of available primes. [#options:432, #primes:7]";
		assertEquals(message, ex.getMessage());
	}

}