package mastercookvn.mastercookvn.booking;

import java.io.Serializable;
import java.util.UUID;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.equipment.EquipmentType;

/** Quantity entered by hand for an equipment type counted per meal rather than by a rate (bulky items). */
@Entity
@Table(name = "meal_equipment_demands")
@Getter
@Setter
public class MealEquipmentDemand {
	@EmbeddedId
	private Key id;

	@MapsId("mealId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@MapsId("equipmentTypeId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "equipment_type_id")
	private EquipmentType equipmentType;

	private int quantity;

	@Embeddable
	public record Key(UUID mealId, UUID equipmentTypeId) implements Serializable {
	}
}
