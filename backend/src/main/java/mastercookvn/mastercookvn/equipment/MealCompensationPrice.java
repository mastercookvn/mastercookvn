package mastercookvn.mastercookvn.equipment;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;
import jakarta.persistence.Column;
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
import mastercookvn.mastercookvn.booking.Meal;

@Entity
@Table(name = "meal_compensation_prices")
@Getter
@Setter
public class MealCompensationPrice {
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

	private String nameSnapshot;

	@Column(precision = 24, scale = 0)
	private BigDecimal unitPriceSnapshot;

	@Embeddable
	public record Key(UUID mealId, UUID equipmentTypeId) implements Serializable {
	}
}
