package mastercookvn.mastercookvn.equipment;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EquipmentDamageHandlingRepository extends EntityRepository<EquipmentDamageHandling> {
	Optional<EquipmentDamageHandling> findByIdempotencyKey(UUID idempotencyKey);


	Page<EquipmentDamageHandling> findByEquipmentTypeId(UUID equipmentTypeId, Pageable pageable);
}
