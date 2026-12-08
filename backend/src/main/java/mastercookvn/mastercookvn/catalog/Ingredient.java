package mastercookvn.mastercookvn.catalog;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "ingredients")
@Getter
@Setter
public class Ingredient extends BaseEntity {
	private String name;

	private String standardUnit;

	@Column(precision = 24, scale = 0)
	private BigDecimal currentPrice;

	private boolean active;
}
