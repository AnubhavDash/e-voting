/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.configuration.setupvoting;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkNotNull;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.Version;

@Entity
@Table(name = "VOTER_AUTHENTICATION_DATA")
public class VoterAuthenticationDataEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "VOTER_AUTHENTICATION_DATA_SEQ_GENERATOR")
	@SequenceGenerator(sequenceName = "VOTER_AUTHENTICATION_DATA_SEQ", allocationSize = 1, name = "VOTER_AUTHENTICATION_DATA_SEQ_GENERATOR")
	private Long id;

	@Column(name = "ELECTION_EVENT_ID")
	private String electionEventId;

	@Column(name = "VERIFICATION_CARD_SET_ID")
	private String verificationCardSetId;

	@Column(name = "VOTING_CARD_SET_ID")
	private String votingCardSetId;

	@Column(name = "BALLOT_BOX_ID")
	private String ballotBoxId;

	@Column(name = "BALLOT_ID")
	private String ballotId;

	@Column(name = "VERIFICATION_CARD_ID")
	private String verificationCardId;

	@Column(name = "VOTING_CARD_ID")
	private String votingCardId;

	@Column(name = "CREDENTIAL_ID")
	private String credentialId;

	@Version
	@Column(name = "CHANGE_CONTROL_ID")
	private Integer changeControlId;

	public VoterAuthenticationDataEntity() {
	}

	public VoterAuthenticationDataEntity(final String electionEventId, final String verificationCardSetId, final String votingCardSetId,
			final String ballotBoxId, final String ballotId, final String verificationCardId, final String votingCardId, final String credentialId) {

		this.electionEventId = validateUUID(electionEventId);
		this.verificationCardSetId = validateUUID(verificationCardSetId);
		this.votingCardSetId = validateUUID(votingCardSetId);
		this.ballotBoxId = validateUUID(ballotBoxId);
		this.ballotId = validateUUID(ballotId);
		this.verificationCardId = validateUUID(verificationCardId);
		this.votingCardId = validateUUID(votingCardId);
		this.credentialId = checkNotNull(credentialId);
	}

	public Long getId() {
		return id;
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public String getVerificationCardSetId() {
		return verificationCardSetId;
	}

	public String getVotingCardSetId() {
		return votingCardSetId;
	}

	public String getBallotBoxId() {
		return ballotBoxId;
	}

	public String getBallotId() {
		return ballotId;
	}

	public String getVerificationCardId() {
		return verificationCardId;
	}

	public String getVotingCardId() {
		return votingCardId;
	}

	public String getCredentialId() {
		return credentialId;
	}

}
