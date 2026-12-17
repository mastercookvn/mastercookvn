package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class CancellationAmounts {
	@Column(name = "refund_basis_deposit", precision = 24, scale = 0)
	private BigDecimal refundBasisDeposit;

	@Column(name = "excess_prepayment", precision = 24, scale = 0)
	private BigDecimal excessPrepayment;

	@Column(name = "refund_rate", precision = 18, scale = 8)
	private BigDecimal refundRate;

	@Column(name = "processing_fee", precision = 24, scale = 0)
	private BigDecimal processingFee;

	@Column(name = "refund_amount", precision = 24, scale = 0)
	private BigDecimal refundAmount;

	@Column(name = "retained_amount", precision = 24, scale = 0)
	private BigDecimal retainedAmount;

	@Column(name = "agreed_additional_charge", precision = 24, scale = 0)
	private BigDecimal agreedAdditionalCharge;
}
