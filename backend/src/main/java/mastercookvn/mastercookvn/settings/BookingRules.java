package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

/**
 * Booking, contract and resource parameters (TS01–TS26) from the business settings in effect, or the documented
 * defaults when no settings row is in effect yet.
 */
public final class BookingRules {
	public static final int SEATS_PER_TABLE = 10;

	private static final BigDecimal DEFAULT_MINIMUM_DEPOSIT_RATE = new BigDecimal("0.5");

	private static final BigDecimal DEFAULT_EQUIPMENT_RESERVE_RATE = new BigDecimal("0.1");

	private static final BigDecimal DEFAULT_MAXIMUM_TABLE_REDUCTION_RATE = new BigDecimal("0.15");

	private static final BigDecimal DEFAULT_FREE_DELIVERY_RADIUS_KM = BigDecimal.TEN;

	private static final BigDecimal DEFAULT_DELIVERY_FEE_PER_KM = new BigDecimal("15000");

	private static final BigDecimal DEFAULT_COMPENSATION_EXEMPT_LOSS_RATE = new BigDecimal("0.01");

	private static final BigDecimal DEFAULT_MONEY_ROUNDING_UNIT = new BigDecimal("500");

	// The specification makes tax a parameter without stating a legal rate; without a settings row no tax is added.
	private static final BigDecimal DEFAULT_TAX_RATE = BigDecimal.ZERO;

	private static final Map<Integer, BigDecimal> DEFAULT_REFUND_TIERS = Map.of(30, BigDecimal.ONE, 15,
			new BigDecimal("0.5"), 0, BigDecimal.ZERO);

	private final BusinessSettings settings;

	/**
	 * @param settings the settings row in effect, or {@code null} to use the documented defaults
	 */
	public BookingRules(BusinessSettings settings) {
		this.settings = settings;
	}


	public static BookingRules defaults() {
		return new BookingRules(null);
	}


	public int recommendedDishCount() {
		return settings == null ? 6 : settings.getRecommendedDishCount();
	}


	public BigDecimal minimumDepositRate() {
		return settings == null ? DEFAULT_MINIMUM_DEPOSIT_RATE : orDefault(settings.getMinimumDepositRate(),
				DEFAULT_MINIMUM_DEPOSIT_RATE);
	}


	public BigDecimal defaultEquipmentReserveRate() {
		return settings == null ? DEFAULT_EQUIPMENT_RESERVE_RATE : orDefault(settings.getDefaultEquipmentReserveRate(),
				DEFAULT_EQUIPMENT_RESERVE_RATE);
	}


	public int quotationValidityDays() {
		return settings == null ? 7 : settings.getQuotationValidityDays();
	}


	public int temporaryHoldHours() {
		return settings == null ? 24 : settings.getTemporaryHoldHours();
	}


	public int minimumAdvanceBookingDays() {
		return settings == null ? 3 : settings.getMinimumAdvanceBookingDays();
	}


	public int maximumAdvanceBookingDays() {
		return settings == null ? 90 : settings.getMaximumAdvanceBookingDays();
	}


	public int minimumServingTables() {
		return settings == null ? 1 : settings.getMinimumServingTables();
	}


	public int dishChangeDeadlineDays() {
		return settings == null ? 5 : settings.getDishChangeDeadlineDays();
	}


	public int tableChangeDeadlineDays() {
		return settings == null ? 3 : settings.getTableChangeDeadlineDays();
	}


	public BigDecimal maximumTableReductionRate() {
		return settings == null ? DEFAULT_MAXIMUM_TABLE_REDUCTION_RATE : orDefault(
				settings.getMaximumTableReductionRate(), DEFAULT_MAXIMUM_TABLE_REDUCTION_RATE);
	}


	/** Minimum days before the meal mapped to the share of the deposit refunded, highest threshold first. */
	public Map<Integer, BigDecimal> depositRefundTiers() {
		Map<Integer, BigDecimal> tiers = settings == null || settings.getDepositRefundTiers().isEmpty()
				? DEFAULT_REFUND_TIERS
				: settings.getDepositRefundTiers();
		TreeMap<Integer, BigDecimal> ordered = new TreeMap<>(Comparator.reverseOrder());
		ordered.putAll(tiers);
		return ordered;
	}


	public BigDecimal freeDeliveryRadiusKm() {
		return settings == null ? DEFAULT_FREE_DELIVERY_RADIUS_KM : orDefault(settings.getFreeDeliveryRadiusKm(),
				DEFAULT_FREE_DELIVERY_RADIUS_KM);
	}


	public BigDecimal deliveryFeePerKm() {
		return settings == null ? DEFAULT_DELIVERY_FEE_PER_KM : orDefault(settings.getDeliveryFeePerKm(),
				DEFAULT_DELIVERY_FEE_PER_KM);
	}


	public int staffArrivalBeforeHours() {
		return settings == null ? 3 : settings.getStaffArrivalBeforeHours();
	}


	public int equipmentCleaningBufferHours() {
		return settings == null ? 12 : settings.getEquipmentCleaningBufferHours();
	}


	public int maximumWorkingHoursPerDay() {
		return settings == null ? 12 : settings.getMaximumWorkingHoursPerDay();
	}


	public int minimumRestHoursBetweenShifts() {
		return settings == null ? 8 : settings.getMinimumRestHoursBetweenShifts();
	}


	public int setupTablesPerServer() {
		return settings == null ? 3 : settings.getSetupTablesPerServer();
	}


	public int servingTablesPerCook() {
		return settings == null ? 5 : settings.getServingTablesPerCook();
	}


	public int minimumCooks() {
		return settings == null ? 2 : settings.getMinimumCooks();
	}


	public int driversPerTenTables() {
		return settings == null ? 2 : settings.getDriversPerTenTables();
	}


	public BigDecimal compensationExemptLossRate() {
		return settings == null ? DEFAULT_COMPENSATION_EXEMPT_LOSS_RATE : orDefault(
				settings.getCompensationExemptLossRate(), DEFAULT_COMPENSATION_EXEMPT_LOSS_RATE);
	}


	public BigDecimal moneyRoundingUnit() {
		return settings == null ? DEFAULT_MONEY_ROUNDING_UNIT : orDefault(settings.getMoneyRoundingUnit(),
				DEFAULT_MONEY_ROUNDING_UNIT);
	}


	public BigDecimal taxRate() {
		return settings == null ? DEFAULT_TAX_RATE : orDefault(settings.getTaxRate(), DEFAULT_TAX_RATE);
	}


	private static BigDecimal orDefault(BigDecimal value, BigDecimal fallback) {
		return value == null ? fallback : value;
	}
}
