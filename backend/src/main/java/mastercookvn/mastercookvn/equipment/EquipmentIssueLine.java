package mastercookvn.mastercookvn.equipment;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "equipment_issue_lines")
@Getter
@Setter
public class EquipmentIssueLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id")
	private EquipmentIssue issue;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "equipment_type_id")
	private EquipmentType equipmentType;

	private String nameSnapshot;

	private String unitSnapshot;

	private int plannedQuantity;

	private int quantity;
}
