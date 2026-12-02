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
import mastercookvn.mastercookvn.catalog.Service;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "meal_services")
@Getter
@Setter
public class MealService extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "service_id")
	private Service service;

	private String nameSnapshot;

	private String unitSnapshot;

	@Column(precision = 24, scale = 6)
	private BigDecimal quantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal unitPriceSnapshot;
}
