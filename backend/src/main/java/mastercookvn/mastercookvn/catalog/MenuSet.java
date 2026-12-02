package mastercookvn.mastercookvn.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "menu_sets")
@Getter
@Setter
public class MenuSet extends BaseEntity {
	private String name;

	private String description;

	private boolean available;
}
