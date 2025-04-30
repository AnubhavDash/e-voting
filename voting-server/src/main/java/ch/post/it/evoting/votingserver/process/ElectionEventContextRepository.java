/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.process;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public interface ElectionEventContextRepository extends CrudRepository<ElectionEventContextEntity, String> {

	@Query("select new ch.post.it.evoting.votingserver.process.ElectionEventDTO("
			+ "eece.electionEventId, "
			+ "eece.electionEventAlias, "
			+ "eece.electionEventDescription) "
			+ "from ElectionEventContextEntity eece")
	List<ElectionEventDTO> findAllElectionEvents();
}
