/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.commandmessaging;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public interface CommandRepository extends CrudRepository<CommandEntity, CommandId> {

	boolean existsByContextIdAndContext(String contextId, String context);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	List<CommandEntity> findAllByContextIdAndContextAndNodeId(String contextId, String context, Integer nodeId);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	@Query("select e.correlationId from CommandEntity e where e.contextId =?1 and e.context =?2 and e.nodeId =?3 and e.requestPayload is not null")
	Optional<String> findCorrelationId(String contextId, String context, Integer nodeId);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	List<CommandEntity> findAllByCorrelationId(String correlationId);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	List<CommandEntity> findAllByCorrelationIdAndResponsePayloadIsNotNull(String correlationId);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	Integer countByCorrelationIdAndResponsePayloadIsNotNull(String correlationId);

	@Transactional(isolation = Isolation.SERIALIZABLE)
	@Query("select distinct c.contextId from CommandEntity c where c.context = ?1 and c.contextId like ?2%")
	List<String> findAllDistinctContextIdsByContextAndContextIdLike(String context, String contextId);
}
