package mastercookvn.mastercookvn.equipment;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;

@Entity
@Table(name = "equipment_types")
@Getter
@Setter
public class EquipmentType extends BaseEntity {
	private String name;

	private String unit;

	@Enumerated(EnumType.STRING)
	private EquipmentBasis basis;

	@Column(precision = 24, scale = 6)
	private BigDecimal rate;

	@Column(precision = 18, scale = 8)
	private BigDecimal reserve;

	private int minimum;

	@Column(precision = 24, scale = 0)
	private BigDecimal compensation;

	private int owned;

	private int ready;

	private int inUse;

	private int damaged;

	private boolean active;
}
