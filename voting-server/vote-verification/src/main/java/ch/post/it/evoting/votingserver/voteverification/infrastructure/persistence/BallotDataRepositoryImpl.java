/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.infrastructure.persistence;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import ch.post.it.evoting.votingserver.commons.infrastructure.exception.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.persistence.BaseRepositoryImpl;
import ch.post.it.evoting.votingserver.voteverification.domain.model.ballot.BallotDataEntity;
import ch.post.it.evoting.votingserver.voteverification.domain.model.ballot.BallotDataRepository;

/**
 * The implementation for the ballot data repository with jpa.
 */
public class BallotDataRepositoryImpl extends BaseRepositoryImpl<BallotDataEntity, String> implements BallotDataRepository {

	private static final String PARAMETER_BALLOT_ID = "ballotId";
	private static final String PARAMETER_ELECTION_EVENT_ID = "electionEventId";

	/**
	 * Searches for a ballot data with the given electionEventId and ballotId. This implementation uses database access by executing a SQL-query to
	 * select the data to be retrieved.
	 *
	 * @param electionEventId - the identifier of the election event.
	 * @param ballotId        - the external identifier of the ballot.
	 * @return a entity representing the ballot data.
	 * @throws ResourceNotFoundException if ballot is not found.
	 */
	@Override
	public BallotDataEntity findByElectionEventIdAndBallotId(final String electionEventId, final String ballotId) throws ResourceNotFoundException {
		final TypedQuery<BallotDataEntity> query = entityManager.createQuery(
				"SELECT b FROM BallotDataEntity b WHERE b.electionEventId = :electionEventId AND b.ballotId = :ballotId",
				BallotDataEntity.class);
		query.setParameter(PARAMETER_ELECTION_EVENT_ID, electionEventId);
		query.setParameter(PARAMETER_BALLOT_ID, ballotId);
		try {
			return query.getSingleResult();
		} catch (final NoResultException e) {
			throw new ResourceNotFoundException(
					String.format("Ballot data entity not found. [electionEventId: %s, ballotId: %s]", electionEventId, ballotId), e);
		}
	}
}
