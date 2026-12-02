package mastercookvn.mastercookvn.catalog;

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

@Entity
@Table(name = "recipe_lines")
@Getter
@Setter
public class RecipeLine {
	@EmbeddedId
	private Key id;

	@MapsId("dishId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dish_id")
	private Dish dish;

	@MapsId("ingredientId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingredient_id")
	private Ingredient ingredient;

	@Column(precision = 24, scale = 6)
	private BigDecimal standardQuantity;

	@Embeddable
	public record Key(UUID dishId, UUID ingredientId) implements Serializable {
	}
}
