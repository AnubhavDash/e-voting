/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.processor;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public interface VerificationCardRepository extends CrudRepository<VerificationCardEntity, String> {

	Optional<VerificationCardEntity> findByVotingCardId(final String votingCardId);

	Optional<VerificationCardEntity> findByCredentialId(final String credentialId);

	@Query("select v from VerificationCardEntity v where v.votingCardId LIKE %?1%")
	List<VerificationCardEntity> findAllByContainingPartialId(final String partialId);

	@Query("select count(v) from VerificationCardEntity v where v.votingCardId LIKE %?1%")
	long countVerificationCardByContainingPartialId(final String partialId);
}