/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.generators;

import static ch.post.it.evoting.cryptoprimitives.collection.ImmutableList.toImmutableList;
import static ch.post.it.evoting.cryptoprimitives.hashing.HashFactory.createHash;
import static ch.post.it.evoting.cryptoprimitives.math.RandomFactory.createRandom;

import java.util.stream.IntStream;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableByteArray;
import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.GqGroupGenerator;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ZqGroupGenerator;
import ch.post.it.evoting.domain.tally.disputeresolver.ControlComponentExtractedVerificationCardsPayload;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;
import ch.post.it.evoting.evotinglibraries.domain.UUIDGenerator;
import ch.post.it.evoting.evotinglibraries.domain.extractedelectionevent.ExtractedVerificationCard;
import ch.post.it.evoting.evotinglibraries.domain.extractedelectionevent.generators.ExtractedVerificationCardGenerator;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

public class ControlComponentExtractedVerificationCardsPayloadGenerator {

	private static final Hash hash = createHash();
	private static final Random random = createRandom();
	private static final UUIDGenerator uuidGenerator = UUIDGenerator.getInstance();

	final GqGroup encryptionGroup;
	final GqGroupGenerator gqGroupGenerator;
	final ElGamalGenerator elGamalGenerator;
	final ZqGroupGenerator zqGroupGenerator;
	final ExtractedVerificationCardGenerator extractedVerificationCardGenerator;

	public ControlComponentExtractedVerificationCardsPayloadGenerator(final GqGroup encryptionGroup) {
		this.encryptionGroup = encryptionGroup;
		this.gqGroupGenerator = new GqGroupGenerator(encryptionGroup);
		this.elGamalGenerator = new ElGamalGenerator(encryptionGroup);
		final ZqGroup zqGroup = ZqGroup.sameOrderAs(encryptionGroup);
		this.zqGroupGenerator = new ZqGroupGenerator(zqGroup);
		this.extractedVerificationCardGenerator = new ExtractedVerificationCardGenerator(encryptionGroup);
	}

	public ControlComponentExtractedVerificationCardsPayloadGenerator() {
		this(GroupTestData.getLargeGqGroup());
	}

	public ImmutableList<ControlComponentExtractedVerificationCardsPayload> generate() {
		final String electionEventId = uuidGenerator.generate();

		return ControlComponentNode.ids().stream()
				.map(nodeId -> generate(electionEventId, nodeId))
				.collect(toImmutableList());
	}

	public ControlComponentExtractedVerificationCardsPayload generate(final String electionEventId, final int nodeId) {
		final int numberOfVerificationCardSets = random.genRandomInteger(4) + 1;
		final int numberOfVerificationCards = random.genRandomInteger(2) + 1;
		final ImmutableList<ExtractedVerificationCard> extractedVerificationCards = IntStream.range(0,
						numberOfVerificationCardSets * numberOfVerificationCards)
				.mapToObj(i -> extractedVerificationCardGenerator.generate())
				.collect(toImmutableList());

		final ControlComponentExtractedVerificationCardsPayload controlComponentExtractedVerificationCardsPayload = new ControlComponentExtractedVerificationCardsPayload(
				encryptionGroup, electionEventId, nodeId, extractedVerificationCards);

		final ImmutableByteArray payloadHash = hash.recursiveHash(controlComponentExtractedVerificationCardsPayload);
		final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature(payloadHash);
		controlComponentExtractedVerificationCardsPayload.setSignature(signature);

		return controlComponentExtractedVerificationCardsPayload;
	}
}
