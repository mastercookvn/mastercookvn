package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "equipment_purchases")
@Getter
@Setter
public class EquipmentPurchase extends BaseEntity {
	private String code;

	private OffsetDateTime enteredAt;

	private String supplierName;

	private String supplierPhone;

	private String notes;

	private UUID idempotencyKey;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "entered_by_id")
	private Account enteredBy;
}
