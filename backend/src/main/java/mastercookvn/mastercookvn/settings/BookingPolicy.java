package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class BookingPolicy {
	@Column(name = "minimum_deposit_rate", precision = 18, scale = 8)
	private BigDecimal minimumDepositRate;

	@Column(name = "maximum_deposit_rate", precision = 18, scale = 8)
	private BigDecimal maximumDepositRate;

	@Column(name = "quotation_validity_days")
	private int quotationValidityDays;

	@Column(name = "temporary_hold_hours")
	private int temporaryHoldHours;

	@Column(name = "qr_validity_minutes")
	private int qrValidityMinutes;

	@Column(name = "minimum_advance_booking_days")
	private int minimumAdvanceBookingDays;

	@Column(name = "maximum_advance_booking_days")
	private int maximumAdvanceBookingDays;

	@Column(name = "minimum_serving_tables")
	private int minimumServingTables;

	@Column(name = "dish_change_deadline_days")
	private int dishChangeDeadlineDays;

	@Column(name = "table_change_deadline_days")
	private int tableChangeDeadlineDays;

	@Column(name = "maximum_table_reduction_rate", precision = 18, scale = 8)
	private BigDecimal maximumTableReductionRate;
}
