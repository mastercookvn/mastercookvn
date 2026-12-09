package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentPurchaseRepository extends EntityRepository<EquipmentPurchase> {
	@Query("""
			select p from EquipmentPurchase p
			where p.enteredAt >= :from and p.enteredAt < :to
				and (:equipmentTypeId is null or exists (
					select 1 from EquipmentPurchaseLine l
					where l.receipt = p and l.equipmentType.id = :equipmentTypeId))
			""")
	Page<EquipmentPurchase> search(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
			@Param("equipmentTypeId") UUID equipmentTypeId, Pageable pageable);


	Optional<EquipmentPurchase> findByIdempotencyKey(UUID idempotencyKey);


	@Query(value = "select nextval('equipment_purchase_code_seq')", nativeQuery = true)
	long nextCodeNumber();
}
