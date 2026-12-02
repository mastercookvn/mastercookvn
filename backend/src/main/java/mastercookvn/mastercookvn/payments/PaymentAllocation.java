package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "payment_allocations")
@Getter
@Setter
public class PaymentAllocation extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "transaction_id")
	private PaymentTransaction transaction;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@Column(precision = 24, scale = 0)
	private BigDecimal amount;

	@Column(precision = 24, scale = 0)
	private BigDecimal requiredDepositPortion;

	@Column(precision = 24, scale = 0)
	private BigDecimal prepaymentPortion;
}
