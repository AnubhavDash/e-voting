/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.tally;

import static ch.post.it.evoting.cryptoprimitives.math.GroupVector.toGroupVector;

import java.io.IOException;
import java.util.Arrays;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.cryptoprimitives.domain.mapper.DomainObjectMapper;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.PrimeGqElement;

public class TallyComponentVotesPayloadDeserializer extends JsonDeserializer<TallyComponentVotesPayload> {

	@Override
	public TallyComponentVotesPayload deserialize(final JsonParser parser, final DeserializationContext context) throws IOException {

		final ObjectMapper mapper = DomainObjectMapper.getNewInstance();

		final JsonNode node = mapper.readTree(parser);

		final String electionEventId = mapper.readValue(node.get("electionEventId").toString(), String.class);
		final String ballotId = mapper.readValue(node.get("ballotId").toString(), String.class);
		final String ballotBoxId = mapper.readValue(node.get("ballotBoxId").toString(), String.class);

		final JsonNode groupNode = node.get("encryptionGroup");
		final GqGroup encryptionGroup = mapper.readValue(groupNode.toString(), GqGroup.class);

		final PrimeGqElement[][] votesArray = mapper.reader()
				.withAttribute("group", encryptionGroup)
				.readValue(node.get("votes"), PrimeGqElement[][].class);

		final GroupVector<GroupVector<PrimeGqElement, GqGroup>, GqGroup> votes = Arrays.stream(votesArray)
				.map(GroupVector::of)
				.collect(toGroupVector());

		final CryptoPrimitivesSignature signature = mapper.readValue(node.get("signature").toString(), CryptoPrimitivesSignature.class);

		return new TallyComponentVotesPayload(electionEventId, ballotId, ballotBoxId, votes, signature);
	}
}
