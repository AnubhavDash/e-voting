/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Version;

@Entity
@Table(name = "VERIFICATION_CARD_STATE")
public class VerificationCardStateEntity {

	@Id
	private String verificationCardId;

	private String shortChoiceReturnCodes;

	private String shortVoteCastReturnCode;

	private VerificationCardState state;

	private Integer authenticationAttempts;

	private Long lastTimestamp;

	private String lastSuccessfulAuthenticationAttempt;

	@Version
	private Integer changeControlId;

	public VerificationCardStateEntity() {
	}

	public VerificationCardStateEntity(final String verificationCardId) {
		this.verificationCardId = verificationCardId;
		this.state = VerificationCardState.NOT_SENT;
		this.authenticationAttempts = 0;
	}

	public String getVerificationCardId() {
		return verificationCardId;
	}

	public String getShortChoiceReturnCodes() {
		return shortChoiceReturnCodes;
	}

	public void setShortChoiceReturnCodes(final String shortChoiceReturnCodes) {
		this.shortChoiceReturnCodes = shortChoiceReturnCodes;
	}

	public String getShortVoteCastReturnCode() {
		return shortVoteCastReturnCode;
	}

	public void setShortVoteCastReturnCode(final String shortVoteCastReturnCode) {
		this.shortVoteCastReturnCode = shortVoteCastReturnCode;
	}

	public VerificationCardState getState() {
		return state;
	}

	public void setState(final VerificationCardState state) {
		this.state = state;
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

	public String getLastSuccessfulAuthenticationAttempt() {
		return lastSuccessfulAuthenticationAttempt;
	}

	public void setLastSuccessfulAuthenticationAttempt(final String lastSuccessfulAuthenticationChallenge) {
		this.lastSuccessfulAuthenticationAttempt = lastSuccessfulAuthenticationChallenge;
	}

}
