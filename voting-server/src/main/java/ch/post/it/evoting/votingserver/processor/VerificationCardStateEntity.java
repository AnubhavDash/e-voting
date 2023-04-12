/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import java.time.LocalDateTime;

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

	private VerificationCardState verificationCardState;

	private Integer authenticationAttempts;

	private Long lastTimestamp;

	private String lastSuccessfulAuthenticationAttempt;

	private LocalDateTime stateDate;

	@Version
	private Integer changeControlId;

	public VerificationCardStateEntity() {
	}

	public VerificationCardStateEntity(final String verificationCardId) {
		this.verificationCardId = verificationCardId;
		this.verificationCardState = VerificationCardState.NOT_SENT;
		this.authenticationAttempts = 0;
		this.stateDate = LocalDateTime.now();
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

	public VerificationCardState getVerificationCardState() {
		return verificationCardState;
	}

	public void setVerificationCardState(final VerificationCardState verificationCardState) {
		this.verificationCardState = verificationCardState;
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

	public LocalDateTime getStateDate() {
		return stateDate;
	}

	public void setStateDate(final LocalDateTime stateDate) {
		this.stateDate = stateDate;
	}

}