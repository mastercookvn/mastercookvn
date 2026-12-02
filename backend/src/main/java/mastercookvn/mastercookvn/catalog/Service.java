package mastercookvn.mastercookvn.catalog;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "services")
@Getter
@Setter
public class Service extends BaseEntity {
	private String name;

	private String description;

	private String unit;

	@Column(precision = 24, scale = 0)
	private BigDecimal unitPrice;

	private boolean active;
}
