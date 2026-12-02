package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "inventory_lines")
@Getter
@Setter
public class InventoryLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "period_id")
	private InventoryPeriod period;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingredient_id")
	private Ingredient ingredient;

	@Column(precision = 24, scale = 6)
	private BigDecimal openingQuantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal openingValue;

	@Column(precision = 24, scale = 6)
	private BigDecimal purchasedQuantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal purchasedValue;

	@Column(precision = 24, scale = 6)
	private BigDecimal actualClosingQuantity;

	@Column(precision = 24, scale = 6)
	private BigDecimal averageUnitPrice;

	@Column(precision = 24, scale = 0)
	private BigDecimal closingValue;

	@Column(precision = 24, scale = 0)
	private BigDecimal consumptionCost;

	private String notes;
}
