/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.electioninformation.services.infrastructure.persistence;

import javax.ejb.EJB;
import javax.ejb.Stateless;

import ch.post.it.evoting.domain.election.validation.ValidationException;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.DuplicateEntryException;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballotbox.BallotBox;
import ch.post.it.evoting.votingserver.electioninformation.services.domain.model.ballotbox.BallotBoxRepository;

@Stateless
@javax.ejb.ApplicationException(rollback = true)
public class BallotBoxAccess {

	@EJB
	private BallotBoxRepository ballotBoxRepository;

	public BallotBox save(BallotBox ballotBox) throws DuplicateEntryException, ValidationException {
		return insert(ballotBox);
	}

	BallotBox insert(BallotBox ballotBox) throws DuplicateEntryException {
		return ballotBoxRepository.save(ballotBox);
	}

}
