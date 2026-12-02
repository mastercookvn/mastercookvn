package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "business_settings")
@Getter
@Setter
public class BusinessSettings extends BaseEntity {
	@Column(precision = 18, scale = 8)
	private BigDecimal targetFoodCost;

	@Column(precision = 18, scale = 8)
	private BigDecimal taxRate;

	private int recommendedDishCount;

	@Column(precision = 18, scale = 8)
	private BigDecimal minimumDepositRate;

	@Column(precision = 18, scale = 8)
	private BigDecimal maximumDepositRate;

	@Column(precision = 18, scale = 8)
	private BigDecimal defaultEquipmentReserveRate;

	private int quotationValidityDays;

	private int temporaryHoldHours;

	private int qrValidityMinutes;

	private int minimumAdvanceBookingDays;

	private int maximumAdvanceBookingDays;

	private int minimumServingTables;

	private int dishChangeDeadlineDays;

	private int tableChangeDeadlineDays;

	@Column(precision = 18, scale = 8)
	private BigDecimal maximumTableReductionRate;

	@ElementCollection
	@CollectionTable(name = "deposit_refund_tiers", joinColumns = @JoinColumn(name = "settings_id"))
	@MapKeyColumn(name = "minimum_days")
	@Column(name = "refund_rate", precision = 18, scale = 8)
	private Map<Integer, BigDecimal> depositRefundTiers = new HashMap<>();

	@Column(precision = 24, scale = 6)
	private BigDecimal freeDeliveryRadiusKm;

	@Column(precision = 24, scale = 0)
	private BigDecimal deliveryFeePerKm;

	@Column(precision = 24, scale = 6)
	private BigDecimal referenceRadiusKm;

	private int staffArrivalBeforeHours;

	private int equipmentCleaningBufferHours;

	private int maximumWorkingHoursPerDay;

	private int minimumRestHoursBetweenShifts;

	private int setupTablesPerServer;

	private int servingTablesPerCook;

	private int minimumCooks;

	private int driversPerTenTables;

	@Column(precision = 18, scale = 8)
	private BigDecimal compensationExemptLossRate;

	@Column(precision = 24, scale = 0)
	private BigDecimal moneyRoundingUnit;

	private int maximumFailedLoginAttempts;

	private OffsetDateTime effectiveAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "updated_by_id")
	private Account updatedBy;
}
