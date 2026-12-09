package mastercookvn.mastercookvn.equipment;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "equipment_purchase_lines")
@Getter
@Setter
public class EquipmentPurchaseLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receipt_id")
	private EquipmentPurchase receipt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "equipment_type_id")
	private EquipmentType equipmentType;

	private String nameSnapshot;

	private String unitSnapshot;

	private int quantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal unitPrice;
}
