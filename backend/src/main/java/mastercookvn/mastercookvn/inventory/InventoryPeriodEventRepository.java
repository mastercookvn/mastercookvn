package mastercookvn.mastercookvn.inventory;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface InventoryPeriodEventRepository extends Repository<InventoryPeriodEvent, UUID> {
	Optional<InventoryPeriodEvent> findByIdempotencyKey(UUID idempotencyKey);


	<S extends InventoryPeriodEvent> S save(S event);
}
