/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.voting.sendvote;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.MapsId;
import javax.persistence.OneToOne;
import javax.persistence.Table;
import javax.persistence.Version;

import ch.post.it.evoting.controlcomponent.VerificationCardEntity;

@Entity
@Table(name = "PARTIALLY_DECRYPTED_PCC")
public class PartiallyDecryptedPCCEntity {

	@Id
	private Long id;

	@OneToOne(fetch = FetchType.LAZY)
	@MapsId
	@JoinColumn(name = "VERIFICATION_CARD_FK_ID")
	private VerificationCardEntity verificationCardEntity;

	@Version
	private Integer changeControlId;

	@Column(name = "PARTIALLY_DECRYPTED_ENCRYPTED_PCC")
	private byte[] partiallyDecryptedEncryptedPCC;

	public PartiallyDecryptedPCCEntity() {
	}

	public PartiallyDecryptedPCCEntity(final VerificationCardEntity verificationCardEntity, final byte[] partiallyDecryptedEncryptedPCC) {
		this.verificationCardEntity = checkNotNull(verificationCardEntity);
		this.partiallyDecryptedEncryptedPCC = checkNotNull(partiallyDecryptedEncryptedPCC);
	}

	public byte[] getPartiallyDecryptedEncryptedPCC() {
		return Arrays.copyOf(partiallyDecryptedEncryptedPCC, partiallyDecryptedEncryptedPCC.length);
	}

	public VerificationCardEntity getVerificationCardEntity() {
		return verificationCardEntity;
	}

}
