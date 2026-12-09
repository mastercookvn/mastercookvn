package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentIssueRepository extends EntityRepository<EquipmentIssue> {
	@EntityGraph(attributePaths = "meal")
	@Query("""
			select i from EquipmentIssue i
			where i.meal.startsAt >= :from and i.meal.startsAt < :to
				and (:status is null or i.status = :status)
			""")
	Page<EquipmentIssue> search(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
			@Param("status") EquipmentIssueStatus status, Pageable pageable);


	Optional<EquipmentIssue> findByMealId(UUID mealId);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from EquipmentIssue i where i.id = :id")
	Optional<EquipmentIssue> findByIdForUpdate(@Param("id") UUID id);


	@Query("""
			select count(c) > 0 from Contract c
			where c.status = :status
				and c.order.id = (select m.order.id from Meal m where m.id = :mealId)
			""")
	boolean mealHasContractWithStatus(@Param("mealId") UUID mealId, @Param("status") ContractStatus status);


	@Query(value = "select nextval('equipment_issue_code_seq')", nativeQuery = true)
	long nextCodeNumber();
}
