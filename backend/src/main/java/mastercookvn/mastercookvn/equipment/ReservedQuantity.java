package mastercookvn.mastercookvn.equipment;

import java.util.UUID;

/** Total quantity of one equipment type held in a time window. */
public record ReservedQuantity(UUID equipmentTypeId, Long quantity) {
}
