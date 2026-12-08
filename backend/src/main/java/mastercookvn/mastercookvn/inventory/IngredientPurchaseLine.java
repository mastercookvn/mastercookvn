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
@Table(name = "ingredient_purchase_lines")
@Getter
@Setter
public class IngredientPurchaseLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receipt_id")
	private IngredientPurchase receipt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingredient_id")
	private Ingredient ingredient;

	private String unitSnapshot;

	@Column(precision = 24, scale = 6)
	private BigDecimal quantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal unitPrice;
}
