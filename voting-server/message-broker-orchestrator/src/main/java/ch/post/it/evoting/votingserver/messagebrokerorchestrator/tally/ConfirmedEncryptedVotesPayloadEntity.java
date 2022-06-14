package ch.post.it.evoting.votingserver.messagebrokerorchestrator.tally;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.UUIDValidations.validateUUID;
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
@Table(name = "CONFIRMED_ENCRYPTED_VOTES_PAYLOAD")
class ConfirmedEncryptedVotesPayloadEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO, generator = "CONFIRMED_ENCRYPTED_VOTES_PAYLOAD_GENERATOR")
	@SequenceGenerator(name = "CONFIRMED_ENCRYPTED_VOTES_PAYLOAD_GENERATOR", sequenceName = "CONFIRMED_ENCRYPTED_VOTES_PAYLOAD_SEQ", allocationSize = 1)
	private Long id;

	private String electionEventId;

	private String ballotBoxId;

	private int nodeId;

	@Column(name = "PAYLOAD")
	private byte[] confirmedEncryptedVotesPayload;

	@Version
	private Integer changeControlId;

	protected ConfirmedEncryptedVotesPayloadEntity() {
	}

	ConfirmedEncryptedVotesPayloadEntity(final String electionEventId, final String ballotBoxId, final int nodeId,
			final byte[] confirmedEncryptedVotesPayload) {
		this.electionEventId = validateUUID(electionEventId);
		this.ballotBoxId = validateUUID(ballotBoxId);
		this.nodeId = nodeId;
		this.confirmedEncryptedVotesPayload = checkNotNull(confirmedEncryptedVotesPayload);
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public String getBallotBoxId() {
		return ballotBoxId;
	}

	public int getNodeId() {
		return nodeId;
	}

	public byte[] getConfirmedEncryptedVotesPayload() {
		return confirmedEncryptedVotesPayload;
	}
}
