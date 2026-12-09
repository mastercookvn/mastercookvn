package mastercookvn.mastercookvn.equipment;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;

public interface CountLineRepository extends EntityRepository<CountLine> {
	List<CountLine> findByCountReportId(UUID countReportId);
}
