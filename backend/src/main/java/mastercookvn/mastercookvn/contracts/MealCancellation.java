package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Entity
@Table(name = "meal_cancellations")
@Getter
@Setter
public class MealCancellation extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by_id")
	private Account recordedBy;

	private OffsetDateTime requestedAt;

	private String reason;

	@Column(precision = 24, scale = 6)
	private BigDecimal hoursRemaining;

	@Column(precision = 24, scale = 0)
	private BigDecimal refundBasisDeposit;

	@Column(precision = 24, scale = 0)
	private BigDecimal excessPrepayment;

	@Column(precision = 18, scale = 8)
	private BigDecimal refundRate;

	@Column(precision = 24, scale = 0)
	private BigDecimal processingFee;

	@Column(precision = 24, scale = 0)
	private BigDecimal refundAmount;

	@Column(precision = 24, scale = 0)
	private BigDecimal retainedAmount;

	@Column(precision = 24, scale = 0)
	private BigDecimal agreedAdditionalCharge;

	private String agreementNotes;
}
