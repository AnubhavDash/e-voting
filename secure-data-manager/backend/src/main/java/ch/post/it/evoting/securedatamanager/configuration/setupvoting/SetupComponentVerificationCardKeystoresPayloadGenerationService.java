/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
import static ch.post.it.evoting.cryptoprimitives.math.GroupVector.toGroupVector;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.security.SignatureException;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesPayloadSignature;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.cryptoprimitives.math.ZqElement;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystoreService;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.InvalidPayloadSignatureException;
import ch.post.it.evoting.domain.configuration.PrimesMappingTableEntry;
import ch.post.it.evoting.domain.configuration.SetupComponentTallyDataPayload;
import ch.post.it.evoting.domain.configuration.SetupComponentVerificationCardKeystoresPayload;
import ch.post.it.evoting.domain.configuration.VerificationCardKeystore;
import ch.post.it.evoting.securedatamanager.SetupComponentTallyDataPayloadService;
import ch.post.it.evoting.securedatamanager.configuration.StartVotingKeyService;
import ch.post.it.evoting.securedatamanager.configuration.VerificationCardSecretKeyService;
import ch.post.it.evoting.securedatamanager.configuration.setuptally.SetupTallyEBOutput;
import ch.post.it.evoting.securedatamanager.services.infrastructure.votingcardset.VotingCardSetRepository;

/**
 * Creates and persists the setup component verification card keystores payload in the SDM file system.
 */
@Service
@ConditionalOnProperty("role.isConfig")
public class SetupComponentVerificationCardKeystoresPayloadGenerationService {

	private final VotingCardSetRepository votingCardSetRepository;
	private final StartVotingKeyService startVotingKeyService;
	private final SetupComponentVerificationCardKeystoresPayloadService setupComponentVerificationCardKeystoresPayloadService;
	private final VerificationCardSecretKeyService verificationCardSecretKeyService;
	private final GenCredDatAlgorithm genCredDatAlgorithm;
	private final SignatureKeystoreService<Alias> signatureKeystoreService;
	private final SetupComponentTallyDataPayloadService setupComponentTallyDataPayloadService;

	public SetupComponentVerificationCardKeystoresPayloadGenerationService(
			final VotingCardSetRepository votingCardSetRepository,
			final StartVotingKeyService startVotingKeyService,
			final SetupComponentVerificationCardKeystoresPayloadService setupComponentVerificationCardKeystoresPayloadService,
			final VerificationCardSecretKeyService verificationCardSecretKeyService,
			final GenCredDatAlgorithm genCredDatAlgorithm,
			@Qualifier("keystoreServiceSdmConfig")
			final SignatureKeystoreService<Alias> signatureKeystoreService,
			final SetupComponentTallyDataPayloadService setupComponentTallyDataPayloadService) {
		this.votingCardSetRepository = votingCardSetRepository;
		this.startVotingKeyService = startVotingKeyService;
		this.setupComponentVerificationCardKeystoresPayloadService = setupComponentVerificationCardKeystoresPayloadService;
		this.verificationCardSecretKeyService = verificationCardSecretKeyService;
		this.genCredDatAlgorithm = genCredDatAlgorithm;
		this.signatureKeystoreService = signatureKeystoreService;
		this.setupComponentTallyDataPayloadService = setupComponentTallyDataPayloadService;
	}

	public void generate(final String electionEventId,
			final ElGamalMultiRecipientPublicKey choiceReturnCodesEncryptionPublicKey, final SetupTallyEBOutput setupTallyEBOutput) {

		validateUUID(electionEventId);
		checkNotNull(choiceReturnCodesEncryptionPublicKey);
		checkNotNull(setupTallyEBOutput);

		final List<String> votingCardSetIds = votingCardSetRepository.findAllVotingCardSetIds(electionEventId);
		final ElGamalMultiRecipientPublicKey electionPublicKey = setupTallyEBOutput.getElectionPublicKey();

		votingCardSetIds.forEach(votingCardSetId -> {
			final String verificationCardSetId = votingCardSetRepository.getVerificationCardSetId(votingCardSetId);

			final SetupComponentTallyDataPayload setupComponentTallyDataPayload =
					loadSetupComponentTallyDataPayload(electionEventId, verificationCardSetId);
			final GroupVector<PrimesMappingTableEntry, GqGroup> pTable = setupComponentTallyDataPayload.getPrimesMappingTable().getPTable();

			final GroupVector<GqElement, GqGroup> encodedVotingOptions = pTable.stream()
					.map(PrimesMappingTableEntry::encodedVotingOption)
					.collect(GroupVector.toGroupVector());

			final List<String> actualVotingOptions = pTable.stream()
					.map(PrimesMappingTableEntry::actualVotingOption)
					.toList();

			final List<String> verificationCardIds = setupComponentTallyDataPayload.getVerificationCardIds();
			final List<VerificationCardSecretKey> verificationCardSecretKeysList = verificationCardIds.stream()
					.map(verificationCardId -> verificationCardSecretKeyService.load(electionEventId, verificationCardSetId,
							verificationCardId))
					.toList();

			final GroupVector<ZqElement, ZqGroup> verificationCardSecretKeys = verificationCardSecretKeysList.stream()
					.map(payload -> payload.privateKey().stream().toList())
					.flatMap(Collection::stream)
					.collect(toGroupVector());

			final List<String> startVotingKeys = verificationCardIds.stream()
					.map(verificationCardId -> startVotingKeyService.load(electionEventId, verificationCardSetId, verificationCardId))
					.toList();

			final GenCredDatContext genCredDatContext = new GenCredDatContext.Builder()
					.electionEventId(electionEventId)
					.verificationCardSetId(verificationCardSetId)
					.electionPublicKey(electionPublicKey)
					.choiceReturnCodesEncryptionPublicKey(choiceReturnCodesEncryptionPublicKey)
					.encodedVotingOptions(encodedVotingOptions)
					.actualVotingOptions(actualVotingOptions)
					.build();

			final GenCredDatInput genCredDatInput = new GenCredDatInput(verificationCardIds, verificationCardSecretKeys, startVotingKeys);

			final GenCredDatOutput genCredDatOutput = genCredDatAlgorithm.genCredDat(genCredDatContext, genCredDatInput);

			final SetupComponentVerificationCardKeystoresPayload setupComponentVerificationCardKeystoresPayload =
					createSetupComponentVerificationCardKeystoresPayload(electionEventId, verificationCardSetId, verificationCardIds, genCredDatOutput);

			setupComponentVerificationCardKeystoresPayloadService.save(setupComponentVerificationCardKeystoresPayload);
		});
	}

	private SetupComponentVerificationCardKeystoresPayload createSetupComponentVerificationCardKeystoresPayload(final String electionEventId,
			final String verificationCardSetId, final List<String> verificationCardIds, final GenCredDatOutput genCredDatOutput) {
		final List<VerificationCardKeystore> verificationCardKeystores = IntStream.range(0, verificationCardIds.size())
				.mapToObj(i -> new VerificationCardKeystore(verificationCardIds.get(i), genCredDatOutput.verificationCardKeystores().get(i)))
				.toList();

		final SetupComponentVerificationCardKeystoresPayload setupComponentVerificationCardKeystoresPayload = new SetupComponentVerificationCardKeystoresPayload(
				electionEventId, verificationCardSetId, verificationCardKeystores);

		final byte[] signature;
		try {
			signature = signatureKeystoreService.generateSignature(setupComponentVerificationCardKeystoresPayload,
					ChannelSecurityContextData.setupComponentVerificationCardKeyStores(electionEventId, verificationCardSetId));
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format(
							"Could not sign setup component verification card keystores payload. [electionEventId: %s, , verificationCardSetId: %s]",
							electionEventId, verificationCardSetId));
		}

		final CryptoPrimitivesPayloadSignature setupComponentVerificationCardKeystoresPayloadSignature =
				new CryptoPrimitivesPayloadSignature(signature, null);
		setupComponentVerificationCardKeystoresPayload.setSignature(setupComponentVerificationCardKeystoresPayloadSignature);

		return setupComponentVerificationCardKeystoresPayload;
	}

	private SetupComponentTallyDataPayload loadSetupComponentTallyDataPayload(final String electionEventId, final String verificationCardSetId) {
		final SetupComponentTallyDataPayload setupComponentTallyDataPayload =
				setupComponentTallyDataPayloadService.load(electionEventId, verificationCardSetId);

		final CryptoPrimitivesPayloadSignature signature = setupComponentTallyDataPayload.getSignature();

		checkState(signature != null,
				"The signature of the setup component tally data payload is null. [electionEventId: %s, verificationCardSetId: %s]",
				electionEventId, verificationCardSetId);

		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentTallyData(electionEventId, verificationCardSetId);

		final boolean isSignatureValid;
		try {
			isSignatureValid = signatureKeystoreService.verifySignature(Alias.SDM_CONFIG, setupComponentTallyDataPayload,
					additionalContextData, setupComponentTallyDataPayload.getSignature().signatureContents());
		} catch (final SignatureException e) {
			throw new IllegalStateException(
					String.format(
							"Could not verify the signature of the setup component tally data payload. [electionEventId: %s, verificationCardSetId: %s]",
							electionEventId, verificationCardSetId));
		}

		if (!isSignatureValid) {
			throw new InvalidPayloadSignatureException(SetupComponentTallyDataPayload.class,
					String.format("[electionEventId: %s, verificationCardSetId: %s]", electionEventId, verificationCardSetId));
		}

		return setupComponentTallyDataPayload;
	}
}
