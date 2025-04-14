/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.generators;

import static ch.post.it.evoting.cryptoprimitives.collection.ImmutableList.toImmutableList;
import static ch.post.it.evoting.cryptoprimitives.hashing.HashFactory.createHash;
import static ch.post.it.evoting.cryptoprimitives.math.GroupVector.toGroupVector;
import static ch.post.it.evoting.cryptoprimitives.math.RandomFactory.createRandom;
import static ch.post.it.evoting.evotinglibraries.domain.common.Constants.BASE64_ENCODED_HASH_OUTPUT_LENGTH;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableByteArray;
import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.math.Base64Alphabet;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.test.tools.data.GroupTestData;
import ch.post.it.evoting.cryptoprimitives.test.tools.generator.ElGamalGenerator;
import ch.post.it.evoting.domain.preliminaries.extractedelectionevent.ExtractedElectionEvent;
import ch.post.it.evoting.domain.preliminaries.extractedelectionevent.ExtractedVerificationCardSet;
import ch.post.it.evoting.domain.tally.disputeresolver.ControlComponentExtractedElectionEventPayload;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;
import ch.post.it.evoting.evotinglibraries.domain.UUIDGenerator;
import ch.post.it.evoting.evotinglibraries.domain.signature.CryptoPrimitivesSignature;

public class ControlComponentExtractedElectionEventPayloadGenerator {

	private static final Hash hash = createHash();
	private static final Random random = createRandom();
	private static final Base64Alphabet base64Alphabet = Base64Alphabet.getInstance();
	private static final UUIDGenerator uuidGenerator = UUIDGenerator.getInstance();

	final GqGroup encryptionGroup;
	final ElGamalGenerator elGamalGenerator;

	public ControlComponentExtractedElectionEventPayloadGenerator(final GqGroup encryptionGroup) {
		this.encryptionGroup = encryptionGroup;
		this.elGamalGenerator = new ElGamalGenerator(encryptionGroup);
	}

	public ControlComponentExtractedElectionEventPayloadGenerator() {
		this(GroupTestData.getLargeGqGroup());
	}

	public ImmutableList<ControlComponentExtractedElectionEventPayload> generate() {
		final String electionEventId = uuidGenerator.generate();

		return ControlComponentNode.ids().stream()
				.map(nodeId -> generate(electionEventId, nodeId))
				.collect(toImmutableList());
	}

	public ControlComponentExtractedElectionEventPayload generate(final String electionEventId, final int nodeId) {

		final int maximumNumberOfSelections = random.genRandomInteger(8) + 2;
		final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccrChoiceReturnCodesEncryptionPublicKeys = ControlComponentNode.ids().stream()
				.map(i -> elGamalGenerator.genRandomPublicKey(maximumNumberOfSelections))
				.collect(toGroupVector());

		return generate(electionEventId, nodeId, ccrChoiceReturnCodesEncryptionPublicKeys);
	}

	public ControlComponentExtractedElectionEventPayload generate(final String electionEventId, final int nodeId,
			final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccrChoiceReturnCodesEncryptionPublicKeys) {

		final String hashElectionEventContext = random.genRandomString(BASE64_ENCODED_HASH_OUTPUT_LENGTH, base64Alphabet);

		final int maximumNumberOfSelections = ccrChoiceReturnCodesEncryptionPublicKeys.getElementSize();
		final ImmutableList<ExtractedVerificationCardSet> extractedVerificationCardSets = generateExtractedVerificationCardSets(
				maximumNumberOfSelections);

		final ExtractedElectionEvent extractedElectionEvent = new ExtractedElectionEvent(hashElectionEventContext, encryptionGroup, electionEventId,
				ccrChoiceReturnCodesEncryptionPublicKeys, extractedVerificationCardSets);

		final ControlComponentExtractedElectionEventPayload controlComponentExtractedElectionEventPayload = new ControlComponentExtractedElectionEventPayload(
				nodeId, extractedElectionEvent);

		final ImmutableByteArray payloadHash = hash.recursiveHash(controlComponentExtractedElectionEventPayload);
		final CryptoPrimitivesSignature signature = new CryptoPrimitivesSignature(payloadHash);
		controlComponentExtractedElectionEventPayload.setSignature(signature);

		return controlComponentExtractedElectionEventPayload;
	}

	private ImmutableList<ExtractedVerificationCardSet> generateExtractedVerificationCardSets(final int maximumNumberOfSelections) {
		final int numberOfVerificationCardSets = random.genRandomInteger(2) + 1;
		return IntStream.range(0, numberOfVerificationCardSets)
				.mapToObj(i -> {
					final String verificationCardSetId = uuidGenerator.generate();
					final String hashContext = random.genRandomString(BASE64_ENCODED_HASH_OUTPUT_LENGTH, base64Alphabet);
					final int numberOfSelections = random.genRandomInteger(maximumNumberOfSelections - 1) + 1;
					final int numberOfWriteInsPlusOne = random.genRandomInteger(2) + 1;
					final int numberOfEligibleVoters = 10;
					final ImmutableList<String> longVoteCastReturnCodesAllowList = Stream
							.generate(() -> random.genRandomString(BASE64_ENCODED_HASH_OUTPUT_LENGTH, base64Alphabet))
							.limit(numberOfEligibleVoters)
							.collect(toImmutableList());

					return new ExtractedVerificationCardSet(verificationCardSetId, hashContext, numberOfSelections, numberOfWriteInsPlusOne,
							longVoteCastReturnCodesAllowList);
				}).collect(toImmutableList());
	}
}
