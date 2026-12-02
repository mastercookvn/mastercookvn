package mastercookvn.mastercookvn.catalog;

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

@Entity
@Table(name = "menu_set_dishes")
@Getter
@Setter
public class MenuSetDish {
	@EmbeddedId
	private Key id;

	@MapsId("menuSetId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "menu_set_id")
	private MenuSet menuSet;

	@MapsId("dishId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dish_id")
	private Dish dish;

	private int sortOrder;

	@Embeddable
	public record Key(UUID menuSetId, UUID dishId) implements Serializable {
	}
}
