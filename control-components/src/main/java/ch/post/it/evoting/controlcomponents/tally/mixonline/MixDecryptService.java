/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents.tally.mixonline;

import static ch.post.it.evoting.controlcomponents.tally.mixonline.VerifyMixDecOnlineService.VerifyMixDecOnlineContext;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigInteger;
import java.security.SignatureException;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ch.post.it.evoting.controlcomponents.CcmjElectionKeysService;
import ch.post.it.evoting.controlcomponents.ElectionContextService;
import ch.post.it.evoting.controlcomponents.EncryptedVerifiableVoteService;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetInitialPayload;
import ch.post.it.evoting.cryptoprimitives.domain.mixnet.MixnetShufflePayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesPayloadSignature;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientCiphertext;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPrivateKey;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.mixnet.VerifiableShuffle;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.cryptoprimitives.zeroknowledgeproofs.VerifiableDecryptions;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.tally.VerifyMixDecInput;

@Service
class MixDecryptService {

	private static final Logger LOGGER = LoggerFactory.getLogger(MixDecryptService.class);

	private final BallotBoxService ballotBoxService;
	private final ElectionContextService electionContextService;
	private final NewMixDecOnlineService newMixDecOnlineService;
	private final CcmjElectionKeysService ccmjElectionKeysService;
	private final VerifyMixDecOnlineService verifyMixDecOnlineService;
	private final MixnetInitialPayloadService mixnetInitialPayloadService;
	private final EncryptedVerifiableVoteService encryptedVerifiableVoteService;
	private final SignatureKeystoreService<Alias> signatureKeystoreService;

	@Value("${nodeID}")
	private int nodeId;

	MixDecryptService(
			final BallotBoxService ballotBoxService,
			final ElectionContextService electionContextService,
			final NewMixDecOnlineService newMixDecOnlineService,
			final CcmjElectionKeysService ccmjElectionKeysService,
			final VerifyMixDecOnlineService verifyMixDecOnlineService,
			final MixnetInitialPayloadService mixnetInitialPayloadService,
			final EncryptedVerifiableVoteService encryptedVerifiableVoteService,
			final SignatureKeystoreService<Alias> signatureKeystoreService) {
		this.ballotBoxService = ballotBoxService;
		this.electionContextService = electionContextService;
		this.newMixDecOnlineService = newMixDecOnlineService;
		this.ccmjElectionKeysService = ccmjElectionKeysService;
		this.verifyMixDecOnlineService = verifyMixDecOnlineService;
		this.mixnetInitialPayloadService = mixnetInitialPayloadService;
		this.encryptedVerifiableVoteService = encryptedVerifiableVoteService;
		this.signatureKeystoreService = signatureKeystoreService;
	}

	@Transactional
	public MixDecryptServiceOutput performMixDecrypt(final String electionEventId, final String ballotBoxId,
			final List<MixnetShufflePayload> shufflePayloads) {

		final BallotBoxEntity ballotBoxEntity = ballotBoxService.getBallotBox(ballotBoxId);
		final int numberOfWriteInsPlusOne = ballotBoxEntity.getNumberOfWriteInsPlusOne();
		final String verificationCardSetId = ballotBoxEntity.getVerificationCardSetEntity().getVerificationCardSetId();
		final ElGamalMultiRecipientPublicKey electionPublicKey = electionContextService.getElectionPublicKey(electionEventId);
		final List<String> confirmedVotes = encryptedVerifiableVoteService.getConfirmedVotes(verificationCardSetId);

		final MixnetInitialPayload mixnetInitialPayload = mixnetInitialPayloadService.getMixnetInitialPayload(electionEventId, ballotBoxId,
				numberOfWriteInsPlusOne, confirmedVotes, electionPublicKey);
		final CryptoPrimitivesPayloadSignature signature =
				generatePayloadSignature(mixnetInitialPayload, ChannelSecurityContextData.ballotbox(electionEventId, ballotBoxId));
		mixnetInitialPayload.setSignature(signature);
		LOGGER.info("Mixnet initial payload retrieved. [electionEventId: {}, ballotBoxId: {}]", electionEventId, ballotBoxId);

		final ElGamalMultiRecipientPublicKey electoralBoardPublicKey = electionContextService.getElectoralBoardPublicKey(electionEventId);
		final GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccmElectionPublicKeys = electionContextService.getCcmElectionPublicKeys(
				electionEventId);
		final List<VerifiableDecryptions> precedingVerifiableDecryptions = shufflePayloads.stream()
				.map(MixnetShufflePayload::getVerifiableDecryptions)
				.toList();
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> initialCiphertexts = GroupVector.from(
				mixnetInitialPayload.getEncryptedVotes());

		// The first node has nothing to verify.
		if (nodeId != 1) {
			final VerifyMixDecOnlineContext verifyMixDecOnlineContext = new VerifyMixDecOnlineContext(nodeId, electionEventId, ballotBoxId,
					numberOfWriteInsPlusOne);

			final List<VerifiableShuffle> precedingVerifiableShuffledVotes = shufflePayloads.stream()
					.map(MixnetShufflePayload::getVerifiableShuffle)
					.toList();
			final VerifyMixDecInput verifyMixDecInput = new VerifyMixDecInput(initialCiphertexts, precedingVerifiableShuffledVotes,
					precedingVerifiableDecryptions, electionPublicKey, ccmElectionPublicKeys, electoralBoardPublicKey);

			if (!verifyMixDecOnlineService.verifyMixDecOnline(verifyMixDecOnlineContext, verifyMixDecInput)) {
				throw new IllegalStateException(String.format(
						"The preceding control-component's mixing and decryption proofs are invalid. [electionEventId: %s, ballotBoxId: %s]",
						electionEventId, ballotBoxId));
			}
			LOGGER.info("The preceding control-component's mixing and decryption proofs are valid. [electionEventId: {}, ballotBoxId: {}]",
					electionEventId, ballotBoxId);
		}

		final MixDecryptContext mixDecryptContext = new MixDecryptContext(electionEventId, ballotBoxId, numberOfWriteInsPlusOne);
		final ElGamalMultiRecipientPrivateKey ccmjElectionSecretKey = ccmjElectionKeysService.getCcmjElectionKeyPair(electionEventId).getPrivateKey();
		final GroupVector<ElGamalMultiRecipientCiphertext, GqGroup> partiallyDecryptedVotes;
		if (nodeId == 1) {
			partiallyDecryptedVotes = initialCiphertexts;
		} else {
			partiallyDecryptedVotes = precedingVerifiableDecryptions.get(precedingVerifiableDecryptions.size() - 1).getCiphertexts();
		}
		final MixDecryptInput mixDecryptInput = new MixDecryptInput(partiallyDecryptedVotes, ccmElectionPublicKeys, electoralBoardPublicKey,
				ccmjElectionSecretKey);

		final MixDecryptOutput mixDecryptOutput = newMixDecOnlineService.mixDecOnline(mixDecryptContext, mixDecryptInput);
		LOGGER.info("Ballot box successfully mixed. [electionEventId: {}, ballotBoxId: {}]", electionEventId, ballotBoxId);

		final GqGroup encryptionGroup = electionPublicKey.getGroup();
		final VerifiableDecryptions verifiableDecryptions = mixDecryptOutput.verifiableDecryptions();
		final VerifiableShuffle verifiableShuffle = mixDecryptOutput.verifiableShuffle();
		final GqElement identity = GqElement.GqElementFactory.fromValue(BigInteger.ONE, encryptionGroup);
		final ElGamalMultiRecipientPublicKey dummyKey = new ElGamalMultiRecipientPublicKey(Collections.singletonList(identity));
		final MixnetShufflePayload mixnetShufflePayload = new MixnetShufflePayload(electionEventId, ballotBoxId, encryptionGroup,
				verifiableDecryptions, verifiableShuffle, dummyKey, dummyKey, dummyKey, nodeId);
		mixnetShufflePayload.setSignature(signature);

		return new MixDecryptServiceOutput(mixnetInitialPayload, mixnetShufflePayload);
	}

	private CryptoPrimitivesPayloadSignature generatePayloadSignature(final Hashable payload, final Hashable additionalContextData) {

		try {
			final byte[] signature = signatureKeystoreService.generateSignature(payload, additionalContextData);

			return new CryptoPrimitivesPayloadSignature(signature, null);

		} catch (final SignatureException se) {
			throw new IllegalStateException(
					String.format("Failed to sign payload [%s, %s]", payload.getClass().getSimpleName(), additionalContextData), se);
		}
	}

	record MixDecryptServiceOutput(MixnetInitialPayload mixnetInitialPayload, MixnetShufflePayload mixnetShufflePayload) {

		MixDecryptServiceOutput(final MixnetInitialPayload mixnetInitialPayload, final MixnetShufflePayload mixnetShufflePayload) {
			this.mixnetInitialPayload = checkNotNull(mixnetInitialPayload);
			this.mixnetShufflePayload = checkNotNull(mixnetShufflePayload);
		}

	}

}
