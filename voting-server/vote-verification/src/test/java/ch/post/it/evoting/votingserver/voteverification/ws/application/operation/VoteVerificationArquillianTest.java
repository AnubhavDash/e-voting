/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.voteverification.ws.application.operation;

import javax.annotation.Resource;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.HeuristicMixedException;
import javax.transaction.HeuristicRollbackException;
import javax.transaction.NotSupportedException;
import javax.transaction.RollbackException;
import javax.transaction.SystemException;
import javax.transaction.UserTransaction;

import org.junit.Before;

public class VoteVerificationArquillianTest {

	@PersistenceContext(unitName = "persistenceUnitJdbc")
	protected EntityManager entityManager;
	@Resource
	UserTransaction userTransaction;

	@Before
	public void cleanDatabase()
			throws NotSupportedException, SystemException, SecurityException, IllegalStateException, RollbackException, HeuristicMixedException,
			HeuristicRollbackException {
		userTransaction.begin();
		entityManager.createQuery("delete from Verification").executeUpdate();
		userTransaction.commit();
	}
}
