package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealSettlementStatus;

@Entity
@Table(name = "meal_settlements")
@Getter
@Setter
public class MealSettlement extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@Column(precision = 24, scale = 0)
	private BigDecimal currentValue;

	@Column(precision = 24, scale = 0)
	private BigDecimal compensation;

	@Column(precision = 24, scale = 0)
	private BigDecimal postCancellationObligation;

	@Column(precision = 24, scale = 0)
	private BigDecimal totalPayable;

	@Enumerated(EnumType.STRING)
	private MealSettlementStatus status;

	private OffsetDateTime closedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "closed_by_id")
	private Account closedBy;
}
