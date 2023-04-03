/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import static com.google.common.base.Preconditions.checkNotNull;

import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.MapsId;
import javax.persistence.OneToOne;
import javax.persistence.Table;
import javax.persistence.Version;

@Entity
@Table(name = "VERIFICATION_CARD_STATE")
public class VerificationCardStateEntity {

	@Id
	private String verificationCardId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "VERIFICATION_CARD_ID", referencedColumnName = "VERIFICATION_CARD_ID")
	private VerificationCardEntity verificationCardEntity;

	private String shortChoiceReturnCodes;

	private String shortVoteCastReturnCode;

	private VerificationCardState state;

	private Integer authenticationAttempts;

	private Long lastTimestamp;

	private String lastSuccessfulAuthenticationChallenge;

	@Version
	private Integer changeControlId;

	public VerificationCardStateEntity() {
	}

	public VerificationCardStateEntity(final VerificationCardEntity verificationCardEntity,
			final String shortChoiceReturnCodes,
			final String shortVoteCastReturnCode, final VerificationCardState state,
			final Integer authenticationAttempts,
			final Long lastTimestamp,
			final String lastSuccessfulAuthenticationChallenge) {
		this.verificationCardEntity = checkNotNull(verificationCardEntity);
		this.shortChoiceReturnCodes = checkNotNull(shortChoiceReturnCodes);
		this.shortVoteCastReturnCode = checkNotNull(shortVoteCastReturnCode);
		this.state = checkNotNull(state);
		this.authenticationAttempts = checkNotNull(authenticationAttempts);
		this.lastTimestamp = checkNotNull(lastTimestamp);
		this.lastSuccessfulAuthenticationChallenge = checkNotNull(lastSuccessfulAuthenticationChallenge);
	}

	public String getVerificationCardId() {
		return verificationCardId;
	}

	public String getShortChoiceReturnCodes() {
		return shortChoiceReturnCodes;
	}

	public String getShortVoteCastReturnCode() {
		return shortVoteCastReturnCode;
	}

	public VerificationCardState getState() {
		return state;
	}

	public Integer getAuthenticationAttempts() {
		return authenticationAttempts;
	}

	public void setAuthenticationAttempts(final Integer authenticationAttempts) {
		this.authenticationAttempts = authenticationAttempts;
	}

	public Long getLastTimestamp() {
		return lastTimestamp;
	}

	public void setLastTimestamp(final Long lastTimestamp) {
		this.lastTimestamp = lastTimestamp;
	}

	public String getLastSuccessfulAuthenticationChallenge() {
		return lastSuccessfulAuthenticationChallenge;
	}

	public void setLastSuccessfulAuthenticationChallenge(final String lastSuccessfulAuthenticationChallenge) {
		this.lastSuccessfulAuthenticationChallenge = lastSuccessfulAuthenticationChallenge;
	}
}
