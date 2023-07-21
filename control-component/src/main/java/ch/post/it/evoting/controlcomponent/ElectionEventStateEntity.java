/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent;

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
@Table(name = "ELECTION_EVENT_STATE")
public class ElectionEventStateEntity {

	@Id
	private Long id;

	@OneToOne(fetch = FetchType.LAZY)
	@MapsId
	@JoinColumn(name = "ELECTION_EVENT_FK_ID")
	private ElectionEventEntity electionEventEntity;

	private ElectionEventState state;

	@Version
	private Integer changeControlId;

	public ElectionEventStateEntity() {
		this.state = ElectionEventState.INITIAL;
	}

	public ElectionEventStateEntity(final ElectionEventEntity electionEventEntity) {
		this.electionEventEntity = checkNotNull(electionEventEntity);
		this.state = ElectionEventState.INITIAL;
	}

	public ElectionEventState getState() {
		return state;
	}

	public void setState(final ElectionEventState state) {
		this.state = checkNotNull(state);
	}

}
