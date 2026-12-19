package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

@Embeddable
@Getter
@Setter
public class MealResourcePlan {
	@Column(name = "equipment_starts_at")
	private OffsetDateTime equipmentStartsAt;

	@Column(name = "equipment_ends_at")
	private OffsetDateTime equipmentEndsAt;

	@Column(name = "original_serving_tables")
	private int originalServingTables;

	@Column(name = "serving_tables")
	private int servingTables;

	@Column(name = "setup_tables")
	private int setupTables;

	@Column(name = "setup_chairs")
	private int setupChairs;

	@ElementCollection
	@CollectionTable(name = "meal_planned_staff", joinColumns = @JoinColumn(name = "meal_id"))
	@MapKeyColumn(name = "position")
	@MapKeyEnumerated(EnumType.STRING)
	@Column(name = "quantity")
	private Map<StaffPosition, Integer> plannedStaffByPosition = new EnumMap<>(StaffPosition.class);

	@ElementCollection
	@CollectionTable(name = "meal_manual_equipment", joinColumns = @JoinColumn(name = "meal_id"))
	@MapKeyColumn(name = "equipment_type_id")
	@Column(name = "quantity")
	private Map<UUID, Integer> manualEquipment = new HashMap<>();
}
