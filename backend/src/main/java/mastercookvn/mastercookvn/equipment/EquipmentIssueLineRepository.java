package mastercookvn.mastercookvn.equipment;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentIssueLineRepository extends EntityRepository<EquipmentIssueLine> {
	@Query("""
			select l from EquipmentIssueLine l
			where l.issue.id in :issueIds
			order by l.nameSnapshot, l.id
			""")
	List<EquipmentIssueLine> findByIssueIds(@Param("issueIds") Collection<UUID> issueIds);


	// Only draft issues are rewritten; lines of issued or cancelled issues are
	// never deleted.
	@Modifying(flushAutomatically = true)
	@Query("delete from EquipmentIssueLine l where l.issue.id = :issueId")
	void deleteDraftLines(@Param("issueId") UUID issueId);
}
