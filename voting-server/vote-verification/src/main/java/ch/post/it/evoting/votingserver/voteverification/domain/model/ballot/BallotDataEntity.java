/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.domain.model.ballot;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;
import javax.persistence.Version;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import ch.post.it.evoting.votingserver.commons.domain.model.Constants;

/**
 * The entity representing a ballot data that contains the ballot json and ballotTexts json.
 */
@Entity
@Table(name = "BALLOT_DATA")
public class BallotDataEntity {

	/**
	 * A provided ballot id which will identify the ballot.
	 */
	@Id
	@Column(name = "BALLOT_ID")
	@NotNull
	@Size(max = Constants.COLUMN_LENGTH_100)
	@JsonProperty("id")
	private String ballotId;

	/**
	 * The identifier of an election event for the current ballot.
	 */
	@Column(name = "ELECTION_EVENT_ID")
	@NotNull
	@Size(max = Constants.COLUMN_LENGTH_100)
	@JsonIgnore
	private String electionEventId;

	/**
	 * The ballot in json format.
	 */
	@Lob
	@Column(name = "BALLOT_JSON")
	@NotNull
	private String ballotJson;

	/**
	 * The ballotTexts in json format.
	 */
	@Lob
	@Column(name = "BALLOT_TEXTS_JSON")
	@NotNull
	private String ballotTextsJson;

	@Version
	@Column(name = "CHANGE_CONTROL_ID")
	@NotNull
	private Integer changeControlId;

	public BallotDataEntity() {
	}

	private BallotDataEntity(final String ballotId, final String electionEventId, final String ballotJson, final String ballotTextsJson) {
		this.ballotId = ballotId;
		this.electionEventId = electionEventId;
		this.ballotJson = ballotJson;
		this.ballotTextsJson = ballotTextsJson;
	}

	public static class Builder {
		private String ballotId;
		private String electionEventId;
		private String ballotJson;
		private String ballotTextsJson;

		public Builder setBallotId(final String ballotId) {
			this.ballotId = ballotId;
			return this;
		}

		public Builder setElectionEventId(final String electionEventId) {
			this.electionEventId = electionEventId;
			return this;
		}

		public Builder setBallotJson(final String ballotJson) {
			this.ballotJson = ballotJson;
			return this;
		}

		public Builder setBallotTextsJson(final String ballotTextsJson) {
			this.ballotTextsJson = ballotTextsJson;
			return this;
		}

		public BallotDataEntity build() {
			return new BallotDataEntity(ballotId, electionEventId, ballotJson, ballotTextsJson);
		}
	}


	public String getBallotId() {
		return ballotId;
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public String getBallotJson() {
		return ballotJson;
	}

	public String getBallotTextsJson() {
		return ballotTextsJson;
	}

	public Integer getChangeControlId() {
		return changeControlId;
	}
}
