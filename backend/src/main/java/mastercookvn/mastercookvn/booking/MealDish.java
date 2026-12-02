package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "meal_dishes")
@Getter
@Setter
public class MealDish extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dish_id")
	private Dish dish;

	private String dishNameSnapshot;

	@Column(precision = 24, scale = 0)
	private BigDecimal standardUnitPriceSnapshot;

	private String notes;
}
