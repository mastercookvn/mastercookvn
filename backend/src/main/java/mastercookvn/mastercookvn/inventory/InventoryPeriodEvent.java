package mastercookvn.mastercookvn.inventory;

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

@Entity
@Table(name = "inventory_period_events")
@Getter
@Setter
public class InventoryPeriodEvent extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "period_id")
	private InventoryPeriod period;

	@Enumerated(EnumType.STRING)
	private InventoryPeriodEventType eventType;

	private String reason;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "actor_id")
	private Account actor;

	private OffsetDateTime occurredAt;

	private UUID idempotencyKey;

	private String closingSnapshot;
}
