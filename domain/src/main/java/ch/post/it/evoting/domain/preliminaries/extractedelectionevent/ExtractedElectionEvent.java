/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.preliminaries.extractedelectionevent;

import static ch.post.it.evoting.cryptoprimitives.collection.ImmutableList.toImmutableList;
import static ch.post.it.evoting.cryptoprimitives.utils.Validations.allEqual;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.hasNoDuplicates;
import static ch.post.it.evoting.evotinglibraries.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableList;
import ch.post.it.evoting.cryptoprimitives.elgamal.ElGamalMultiRecipientPublicKey;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.GroupVector;
import ch.post.it.evoting.evotinglibraries.domain.ControlComponentNode;

/**
 * Represents an extracted election event.
 *
 * @param hashElectionEventContext                 hContext, the hash of the election event context. Must be non-null.
 * @param encryptionGroup                          (p, q, g), the encryption group. Must be non-null.
 * @param electionEventId                          ee, the election event id. Must be non-null and a valid UUID.
 * @param ccrChoiceReturnCodesEncryptionPublicKeys (pk<sub>CCR_1</sub>, pk<sub>CCR_2</sub>, pk<sub>CCR_3</sub>, pk<sub>CCR_4</sub>), the CCR's Choice
 *                                                 Return Codes encryption public keys. Must be non-null.
 * @param extractedVerificationCardSets            evcs, the list of  {@link ExtractedVerificationCardSet}. Must be non-null and not empty.
 */
@JsonDeserialize(using = ExtractedElectionEventDeserializer.class)
public record ExtractedElectionEvent(String hashElectionEventContext,
									 GqGroup encryptionGroup,
									 String electionEventId,
									 GroupVector<ElGamalMultiRecipientPublicKey, GqGroup> ccrChoiceReturnCodesEncryptionPublicKeys,
									 ImmutableList<ExtractedVerificationCardSet> extractedVerificationCardSets) implements HashableList {

	public ExtractedElectionEvent {
		checkNotNull(hashElectionEventContext);
		checkNotNull(encryptionGroup);
		validateUUID(electionEventId);
		checkNotNull(ccrChoiceReturnCodesEncryptionPublicKeys);
		checkNotNull(extractedVerificationCardSets);

		checkArgument(ccrChoiceReturnCodesEncryptionPublicKeys.size() == ControlComponentNode.ids().size(),
				"There must be exactly %s Choice Return Codes encryption public keys.", ControlComponentNode.ids().size());
		checkArgument(allEqual(ccrChoiceReturnCodesEncryptionPublicKeys.stream(), ElGamalMultiRecipientPublicKey::getGroup),
				"The Choice Return Codes encryption public keys must have the same group.");
		checkArgument(encryptionGroup.equals(ccrChoiceReturnCodesEncryptionPublicKeys.getFirst().getGroup()),
				"All parameters must have the same group.");

		checkArgument(!extractedVerificationCardSets.isEmpty(), "The list of extracted verification card sets must not be empty.");
		checkArgument(hasNoDuplicates(
						extractedVerificationCardSets.stream().map(ExtractedVerificationCardSet::verificationCardSetId).collect(toImmutableList())),
				"The verification card set ids must be unique.");
	}

	@Override
	public ImmutableList<? extends Hashable> toHashableForm() {
		return ImmutableList.of(
				HashableString.from(hashElectionEventContext),
				encryptionGroup,
				HashableString.from(electionEventId),
				ccrChoiceReturnCodesEncryptionPublicKeys,
				HashableList.from(extractedVerificationCardSets));
	}

}
