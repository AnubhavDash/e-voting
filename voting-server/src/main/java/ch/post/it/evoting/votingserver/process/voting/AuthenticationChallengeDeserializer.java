/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.process.voting;

import static ch.post.it.evoting.evotinglibraries.domain.ConversionUtils.base64ToBigInteger;

import java.io.IOException;
import java.math.BigInteger;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.post.it.evoting.evotinglibraries.domain.mapper.DomainObjectMapper;

public class AuthenticationChallengeDeserializer extends JsonDeserializer<AuthenticationChallenge> {

	@Override
	public AuthenticationChallenge deserialize(final JsonParser parser, final DeserializationContext context)
			throws IOException {

		final ObjectMapper objectMapper = DomainObjectMapper.getNewInstance();
		final JsonNode node = objectMapper.readTree(parser);

		final String derivedVoterIdentifier = objectMapper.readValue(node.get("derivedVoterIdentifier").toString(), String.class);
		final String derivedAuthenticationChallenge = objectMapper.readValue(node.get("derivedAuthenticationChallenge").toString(), String.class);
		final BigInteger authenticationNonce = base64ToBigInteger(objectMapper.readValue(node.get("authenticationNonce").toString(), String.class));

		return new AuthenticationChallenge(derivedVoterIdentifier, derivedAuthenticationChallenge, authenticationNonce);
	}
}