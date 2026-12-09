package mastercookvn.mastercookvn.equipment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;

public interface CountReportRepository extends EntityRepository<CountReport> {
	Optional<CountReport> findByIssueId(UUID issueId);


	List<CountReport> findByIssueIdIn(Collection<UUID> issueIds);
}
