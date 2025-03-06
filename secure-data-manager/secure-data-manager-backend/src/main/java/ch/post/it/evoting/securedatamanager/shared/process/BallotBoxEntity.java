/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.process;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import ch.post.it.evoting.evotinglibraries.domain.validations.GracePeriodValidation;

@Entity
@Table(name = "BALLOT_BOX")
public class BallotBoxEntity {

	@Id
	@Column(name = "BALLOT_BOX_ID")
	private String ballotBoxId;

	@ManyToOne
	@JoinColumn(name = "ELECTION_EVENT_FK_ID", referencedColumnName = "ELECTION_EVENT_ID")
	private ElectionEventEntity electionEventEntity;

	@Column(name = "DEFAULT_TITLE")
	private String defaultTitle;

	@Column(name = "DEFAULT_DESCRIPTION")
	private String defaultDescription;

	@Column(name = "ALIAS")
	private String alias;

	@Column(name = "DATE_FROM")
	private LocalDateTime dateFrom;

	@Column(name = "DATE_TO")
	private LocalDateTime dateTo;

	@Column(name = "GRACE_PERIOD")
	private Integer gracePeriod;

	@Column(name = "TEST")
	private boolean test;

	@Version
	private int changeControlId;

	public BallotBoxEntity() {
	}

	public BallotBoxEntity(final String ballotBoxId, final ElectionEventEntity electionEventEntity, final String defaultTitle,
			final String defaultDescription, final String alias, final LocalDateTime dateFrom, final LocalDateTime dateTo, final Integer gracePeriod,
			final boolean test) {
		this.ballotBoxId = ballotBoxId;
		this.electionEventEntity = electionEventEntity;
		this.defaultTitle = defaultTitle;
		this.defaultDescription = defaultDescription;
		this.alias = alias;
		this.dateFrom = dateFrom;
		this.dateTo = dateTo;
		this.gracePeriod = GracePeriodValidation.validate(gracePeriod);
		this.test = test;
	}

	public String getBallotBoxId() {
		return ballotBoxId;
	}

	public ElectionEventEntity getElectionEventEntity() {
		return electionEventEntity;
	}

	public String getDefaultTitle() {
		return defaultTitle;
	}

	public String getDefaultDescription() {
		return defaultDescription;
	}

	public String getAlias() {
		return alias;
	}

	public LocalDateTime getDateFrom() {
		return dateFrom;
	}

	public LocalDateTime getDateTo() {
		return dateTo;
	}

	public int getGracePeriod() {
		return gracePeriod;
	}

	public boolean isTest() {
		return test;
	}
}
