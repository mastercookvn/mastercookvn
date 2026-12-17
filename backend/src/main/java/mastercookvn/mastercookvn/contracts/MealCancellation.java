package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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

	@Embedded
	private CancellationAmounts amounts = new CancellationAmounts();

	private String agreementNotes;

	public BigDecimal getRefundBasisDeposit() {
		return amounts.getRefundBasisDeposit();
	}


	public void setRefundBasisDeposit(BigDecimal value) {
		amounts.setRefundBasisDeposit(value);
	}


	public BigDecimal getExcessPrepayment() {
		return amounts.getExcessPrepayment();
	}


	public void setExcessPrepayment(BigDecimal value) {
		amounts.setExcessPrepayment(value);
	}


	public BigDecimal getRefundRate() {
		return amounts.getRefundRate();
	}


	public void setRefundRate(BigDecimal value) {
		amounts.setRefundRate(value);
	}


	public BigDecimal getProcessingFee() {
		return amounts.getProcessingFee();
	}


	public void setProcessingFee(BigDecimal value) {
		amounts.setProcessingFee(value);
	}


	public BigDecimal getRefundAmount() {
		return amounts.getRefundAmount();
	}


	public void setRefundAmount(BigDecimal value) {
		amounts.setRefundAmount(value);
	}


	public BigDecimal getRetainedAmount() {
		return amounts.getRetainedAmount();
	}


	public void setRetainedAmount(BigDecimal value) {
		amounts.setRetainedAmount(value);
	}


	public BigDecimal getAgreedAdditionalCharge() {
		return amounts.getAgreedAdditionalCharge();
	}


	public void setAgreedAdditionalCharge(BigDecimal value) {
		amounts.setAgreedAdditionalCharge(value);
	}
}
