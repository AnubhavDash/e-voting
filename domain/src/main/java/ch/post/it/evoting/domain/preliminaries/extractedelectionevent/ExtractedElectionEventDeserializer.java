/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.preliminaries.extractedelectionevent;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.evotinglibraries.domain.mapper.EncryptionGroupUtils;

public class ExtractedElectionEventDeserializer extends JsonDeserializer<ExtractedElectionEvent> {

	private static final String GROUP_ATTRIBUTE = "group";

	@Override
	public ExtractedElectionEvent deserialize(final JsonParser parser, final DeserializationContext deserializationContext)
			throws IOException {

		final ObjectMapper mapper = (ObjectMapper) parser.getCodec();

		final JsonNode node = mapper.readTree(parser);
		final String hashElectionEventContext = node.get("hashElectionEventContext").asText();

		final JsonNode encryptionGroupNode = node.get("encryptionGroup");
		final GqGroup encryptionGroup = EncryptionGroupUtils.getEncryptionGroup(mapper, encryptionGroupNode);

		final String electionEventId = node.get("electionEventId").asText();

		final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> choiceReturnCodesEncryptionPublicKeys = GroupVector.of(mapper.reader()
				.withAttribute(GROUP_ATTRIBUTE, encryptionGroup)
				.readValue(node.get("ccrChoiceReturnCodesEncryptionPublicKeys").traverse(), ElGamalMultiRecipientPublicKey[].class));

		final ImmutableList<ExtractedVerificationCardSet> extractedVerificationCardSets = mapper.reader()
				.withAttribute(GROUP_ATTRIBUTE, encryptionGroup)
				.readValue(node.get("extractedVerificationCardSets").traverse(), new TypeReference<>() {
				});

		return new ExtractedElectionEvent(hashElectionEventContext, encryptionGroup, electionEventId, choiceReturnCodesEncryptionPublicKeys,
				extractedVerificationCardSets);
	}
}
