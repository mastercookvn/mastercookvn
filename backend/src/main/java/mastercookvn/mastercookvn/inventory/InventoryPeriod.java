package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.UUID;
import jakarta.persistence.Column;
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
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;

@Entity
@Table(name = "inventory_periods")
@Getter
@Setter
public class InventoryPeriod extends BaseEntity {
	private YearMonth month;

	@Enumerated(EnumType.STRING)
	private InventoryPeriodStatus status;

	@Column(precision = 24, scale = 0)
	private BigDecimal dishRevenue;

	@Column(precision = 24, scale = 0)
	private BigDecimal consumptionCost;

	@Column(precision = 18, scale = 8)
	private BigDecimal actualFoodCost;

	@Column(precision = 24, scale = 0)
	private BigDecimal ingredientProfit;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "counted_by_id")
	private Account countedBy;

	private OffsetDateTime countedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "closed_by_id")
	private Account closedBy;

	private OffsetDateTime closedAt;

	private UUID closeIdempotencyKey;
}
