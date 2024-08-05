/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.setup.process.preconfigure;

import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.ID_LENGTH;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.xml.datatype.XMLGregorianCalendar;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.MoreCollectors;

import ch.post.it.evoting.cryptoprimitives.math.Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Base16Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.evotinglibraries.domain.election.BallotBox;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectionEvent;
import ch.post.it.evoting.evotinglibraries.domain.election.ElectoralBoard;
import ch.post.it.evoting.evotinglibraries.domain.election.Identifier;
import ch.post.it.evoting.evotinglibraries.domain.election.VotingCardSet;
import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.AuthorizationObjectType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.AuthorizationType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.ContestDescriptionInformationType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.ContestType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.DomainOfInfluenceType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.ElectoralBoardType;
import ch.post.it.evoting.evotinglibraries.xml.xmlns.evotingconfig.LanguageType;
import ch.post.it.evoting.securedatamanager.shared.JsonConstants;

/**
 * Creates the elections_config.json from the configuration-anonymized.xml and generates the election ids.
 */
public class ElectionsConfigFactory {

	private static final Logger LOGGER = LoggerFactory.getLogger(ElectionsConfigFactory.class);
	private static final String STATUS_LOCKED = "LOCKED";
	private static final String RESOURCE_TYPE_CONFIGURATION = "configuration";

	private static final Random random = RandomFactory.createRandom();
	private static final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
	private static final Alphabet base16Alphabet = Base16Alphabet.getInstance();

	private ElectionsConfigFactory() {
		// static usage only.
	}

	/**
	 * Creates the elections_config file and generates the election ids.
	 *
	 * @param configuration the {@link Configuration} representing the configuration-anonymized. Must be non-null.
	 * @return the elections_config as a {@link ObjectNode}.
	 */
	public static ObjectNode createElectionsConfig(final Configuration configuration) {
		LOGGER.debug("Creating the elections_config...");
		checkNotNull(configuration);

		final List<AuthorizationType> authorizationTypes = configuration.getAuthorizations().getAuthorization();

		final ObjectNode electionEventId = generateIdObjectFor(JsonConstants.ELECTION_EVENT);
		final ObjectNode electoralBoardId = generateIdObjectFor(JsonConstants.ELECTORAL_BOARD);
		final Map<String, AuthorizationTypeIds> authorizationTypeIdsMap = generateAuthorizationTypeIds(authorizationTypes);

		final ArrayNode electionEvents = createElectionEvents(configuration, electionEventId);
		final ArrayNode settings = createSettings(electionEventId);
		final ArrayNode ballotBoxes = createBallotBoxes(authorizationTypes, electionEventId, authorizationTypeIdsMap, electoralBoardId);
		final ArrayNode votingCardSets = createVotingCardSets(configuration, electionEventId, authorizationTypeIdsMap);
		final ArrayNode electoralBoards = createElectoralBoards(configuration, electionEventId, electoralBoardId);

		final ObjectNode electionsConfig = createGenericElectionsConfig(electionEvents, settings, ballotBoxes, votingCardSets, electoralBoards);

		LOGGER.info("Successfully created the elections_config.");

		return electionsConfig;
	}

	private static Map<String, AuthorizationTypeIds> generateAuthorizationTypeIds(final List<AuthorizationType> authorizationTypes) {
		return authorizationTypes.stream()
				.collect(Collectors.toMap(
						AuthorizationType::getAuthorizationIdentification,
						authorizationType -> {
							final ObjectNode ballotBoxId = generateIdObjectFor(JsonConstants.BALLOT_BOX);
							final String votingCardSetId = random.genRandomString(ID_LENGTH, base16Alphabet);

							return new AuthorizationTypeIds(ballotBoxId, votingCardSetId);
						}));
	}

	private static ObjectNode generateIdObjectFor(final String object) {
		return objectMapper.createObjectNode()
				.set(object, objectMapper.createObjectNode()
						.put(JsonConstants.ID, random.genRandomString(ID_LENGTH, base16Alphabet)));
	}

	private static ArrayNode createElectionEvents(final Configuration configuration, final ObjectNode electionEventId) {
		final ContestType contestType = configuration.getContest();
		final String contestDescription = getInLanguage(LanguageType.DE, contestType.getContestDescription().getContestDescriptionInfo(),
				ContestDescriptionInformationType.ContestDescriptionInfo::getLanguage,
				ContestDescriptionInformationType.ContestDescriptionInfo::getContestDescription);
		final int gracePeriod = configuration.getAuthorizations().getAuthorization().getFirst().getAuthorizationGracePeriod();

		final ElectionEvent electionEvent = new ElectionEvent.ElectionEventBuilder()
				.setId(electionEventId.get(JsonConstants.ELECTION_EVENT).get(JsonConstants.ID).asText())
				.setDefaultTitle(contestDescription)
				.setDefaultDescription(contestDescription)
				.setAlias(contestType.getContestIdentification())
				.setDateFrom(toLocalDateTime(contestType.getEvotingFromDate()))
				.setDateTo(toLocalDateTime(contestType.getEvotingToDate()))
				.setGracePeriod(gracePeriod)
				.build();

		final JsonNode electionEventsNode;
		try {
			electionEventsNode = objectMapper.readTree(objectMapper.writeValueAsBytes(List.of(electionEvent)));
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot serialize the ElectionEvent object to a JsonNode.", e);
		}

		return (ArrayNode) electionEventsNode;
	}

	/**
	 * Gets the description of the given description info class in the desired language.
	 *
	 * @param languageType    a {@link LanguageType}. Must not be null.
	 * @param descriptionInfo the list of description info. Must not be null.
	 * @param getLanguage     the method to get the language from the description info. Must not be null.
	 * @param getDescription  the method to get the description from the description info. Must not be null.
	 * @param <T>             the description info class.
	 * @return the description in the desired language.
	 */
	private static <T> String getInLanguage(final LanguageType languageType, final List<T> descriptionInfo,
			final Function<T, LanguageType> getLanguage, final Function<T, String> getDescription) {
		checkNotNull(languageType);
		checkNotNull(descriptionInfo);
		checkNotNull(getLanguage);
		checkNotNull(getDescription);

		return descriptionInfo.stream()
				.filter(info -> getLanguage.apply(info).equals(languageType))
				.map(getDescription)
				.collect(MoreCollectors.onlyElement());
	}

	private static ArrayNode createSettings(final ObjectNode electionEventId) {
		return objectMapper.createArrayNode()
				.add(objectMapper.createObjectNode()
						.setAll(electionEventId));
	}

	private static ArrayNode createBallotBoxes(final List<AuthorizationType> authorizationTypes, final ObjectNode electionEventId,
			final Map<String, AuthorizationTypeIds> authorizationTypeIdsMap, final ObjectNode electoralBoardId) {
		return authorizationTypes.stream()
				.map(authorizationType -> {
					final AuthorizationTypeIds authorizationTypeIds = authorizationTypeIdsMap.get(authorizationType.getAuthorizationIdentification());
					final ObjectNode ballotBoxId = authorizationTypeIds.ballotBoxId();
					return createBallotBox(authorizationType, electionEventId, ballotBoxId, electoralBoardId);
				})
				.reduce(objectMapper.createArrayNode(), ArrayNode::add, ArrayNode::addAll);
	}

	private static JsonNode createBallotBox(final AuthorizationType authorizationType, final ObjectNode electionEventId, final ObjectNode ballotBoxId,
			final ObjectNode electoralBoardId) {

		final Identifier electionEvent = new Identifier(electionEventId.get(JsonConstants.ELECTION_EVENT).get(JsonConstants.ID).asText());
		final Identifier electoralBoard = new Identifier(electoralBoardId.get(JsonConstants.ELECTORAL_BOARD).get(JsonConstants.ID).asText());

		final BallotBox ballotBox = new BallotBox.BallotBoxBuilder()
				.setId(ballotBoxId.get(JsonConstants.BALLOT_BOX).get(JsonConstants.ID).asText())
				.setDefaultTitle(authorizationType.getAuthorizationName())
				.setDefaultDescription(authorizationType.getAuthorizationAlias())
				.setAlias(authorizationType.getAuthorizationIdentification())
				.setDateFrom(toLocalDateTime(authorizationType.getAuthorizationFromDate()))
				.setDateTo(toLocalDateTime(authorizationType.getAuthorizationToDate()))
				.setTest(authorizationType.isAuthorizationTest())
				.setStatus(STATUS_LOCKED)
				.setGracePeriod(authorizationType.getAuthorizationGracePeriod())
				.setElectionEvent(electionEvent)
				.setElectoralBoard(electoralBoard)
				.build();

		final JsonNode ballotBoxNode;
		try {
			ballotBoxNode = objectMapper.readTree(objectMapper.writeValueAsBytes(ballotBox));
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot serialize the BallotBox object to a JsonNode.", e);
		}

		return ballotBoxNode;
	}

	private static LocalDateTime toLocalDateTime(final XMLGregorianCalendar xmlGregorianCalendar) {
		return OffsetDateTime.parse(xmlGregorianCalendar.toXMLFormat(), DateTimeFormatter.ISO_DATE_TIME)
				.atZoneSameInstant(ZoneId.systemDefault())
				.toLocalDateTime();
	}

	private static ArrayNode createVotingCardSets(final Configuration configuration, final ObjectNode electionEventId,
			final Map<String, AuthorizationTypeIds> authorizationTypeIdsMap) {
		return configuration.getAuthorizations().getAuthorization().stream()
				.map(authorizationType -> {
					final AuthorizationTypeIds authorizationTypeIds = authorizationTypeIdsMap.get(authorizationType.getAuthorizationIdentification());
					final ObjectNode ballotBoxId = authorizationTypeIds.ballotBoxId();
					final String votingCardSetId = authorizationTypeIds.votingCardSetId();

					return createVotingCardSet(configuration, authorizationType, electionEventId, ballotBoxId, votingCardSetId);
				})
				.reduce(objectMapper.createArrayNode(), ArrayNode::add, ArrayNode::addAll);
	}

	private static JsonNode createVotingCardSet(final Configuration configuration, final AuthorizationType authorizationType,
			final ObjectNode electionEventId, final ObjectNode ballotBoxId, final String votingCardSetId) {
		final int numberOfVotingCardsToGenerate = (int) configuration.getRegister().getVoter().stream()
				.filter(voterType -> voterType.getAuthorization().equals(authorizationType.getAuthorizationIdentification()))
				.count();
		final Identifier electionEvent = new Identifier(electionEventId.get(JsonConstants.ELECTION_EVENT).get(JsonConstants.ID).asText());
		final Identifier ballotBox = new Identifier(ballotBoxId.get(JsonConstants.BALLOT_BOX).get(JsonConstants.ID).asText());
		final List<String> domainsOfInfluence = authorizationType.getAuthorizationObject().stream()
				.map(AuthorizationObjectType::getDomainOfInfluence)
				.map(DomainOfInfluenceType::getDomainOfInfluenceIdentification)
				.toList();

		final VotingCardSet votingCardSet = new VotingCardSet.VotingCardSetBuilder()
				.setId(votingCardSetId)
				.setDefaultTitle(VotingCardSet.PREFIX + authorizationType.getAuthorizationName())
				.setDefaultDescription(VotingCardSet.PREFIX + authorizationType.getAuthorizationAlias())
				.setAlias(VotingCardSet.PREFIX + authorizationType.getAuthorizationIdentification())
				.setNumberOfVotingCardsToGenerate(numberOfVotingCardsToGenerate)
				.setVerificationCardSetId(random.genRandomString(ID_LENGTH, base16Alphabet))
				.setStatus(STATUS_LOCKED)
				.setElectionEvent(electionEvent)
				.setBallotBox(ballotBox)
				.setDomainsOfInfluence(domainsOfInfluence)
				.build();

		final JsonNode votingCardSetNode;
		try {
			votingCardSetNode = objectMapper.readTree(objectMapper.writeValueAsBytes(votingCardSet));
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot serialize the VotingCardSet object to a JsonNode.", e);
		}

		return votingCardSetNode;
	}

	private static ArrayNode createElectoralBoards(final Configuration configuration, final ObjectNode electionEventId,
			final ObjectNode electoralBoardId) {
		final ElectoralBoardType electoralBoardType = configuration.getContest().getElectoralBoard();
		final List<String> boardMembers = electoralBoardType.getElectoralBoardMembers().getElectoralBoardMemberName();
		final Identifier electionEvent = new Identifier(electionEventId.get(JsonConstants.ELECTION_EVENT).get(JsonConstants.ID).asText());

		final ElectoralBoard electoralBoard = new ElectoralBoard.ElectoralBoardBuilder()
				.setId(electoralBoardId.get(JsonConstants.ELECTORAL_BOARD).get(JsonConstants.ID).asText())
				.setDefaultTitle(electoralBoardType.getElectoralBoardName())
				.setDefaultDescription(electoralBoardType.getElectoralBoardDescription())
				.setAlias(electoralBoardType.getElectoralBoardIdentification())
				.setStatus(STATUS_LOCKED)
				.setBoardMembers(boardMembers)
				.setElectionEvent(electionEvent)
				.build();

		final JsonNode electoralBoardNode;
		try {
			electoralBoardNode = objectMapper.readTree(objectMapper.writeValueAsBytes(List.of(electoralBoard)));
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot serialize the ElectoralBoard object to a JsonNode.", e);
		}

		return (ArrayNode) electoralBoardNode;
	}

	private static ObjectNode createGenericElectionsConfig(final ArrayNode electionEvents, final ArrayNode settings,
			final ArrayNode ballotBoxes, final ArrayNode votingCardSets, final ArrayNode electoralBoards) {

		final ObjectNode electionsConfig = objectMapper.createObjectNode();
		electionsConfig.put(JsonConstants.RESOURCE_TYPE, RESOURCE_TYPE_CONFIGURATION);
		electionsConfig.set(JsonConstants.ELECTION_EVENTS, electionEvents);
		electionsConfig.set(JsonConstants.SETTINGS, settings);
		electionsConfig.set(JsonConstants.BALLOT_BOXES, ballotBoxes);
		electionsConfig.set(JsonConstants.VOTING_CARD_SETS, votingCardSets);
		electionsConfig.set(JsonConstants.ELECTORAL_BOARDS, electoralBoards);

		return electionsConfig;
	}

	record AuthorizationTypeIds(ObjectNode ballotBoxId, String votingCardSetId) {
	}

	record VoteTypeAttributeIds(String attributeQuestionId, Map<String, String> attributeAnswerId) {
	}

	/**
	 * @param listsAttributeId    null if there are no non-empty lists in the election.
	 * @param listAttributeIdsMap null if there are no non-empty lists in the election.
	 */
	record ElectionTypeAttributeIds(String candidatesAttributeId, Map<String, String> candidateAttributeIdsMap, String listsAttributeId,
									Map<String, String> listAttributeIdsMap) {
	}
}
