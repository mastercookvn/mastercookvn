package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentDamageAction;

@Entity
@Table(name = "equipment_damage_handling")
@Getter
@Setter
public class EquipmentDamageHandling extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "equipment_type_id")
	private EquipmentType equipmentType;

	private int quantity;

	@Enumerated(EnumType.STRING)
	private EquipmentDamageAction type;

	private String reason;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by_id")
	private Account recordedBy;

	private OffsetDateTime occurredAt;

	private UUID idempotencyKey;
}
