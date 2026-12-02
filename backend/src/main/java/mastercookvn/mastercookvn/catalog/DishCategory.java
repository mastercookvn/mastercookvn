package mastercookvn.mastercookvn.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "dish_categories")
@Getter
@Setter
public class DishCategory extends BaseEntity {
	private String name;

	private int sortOrder;

	private boolean active;
}
