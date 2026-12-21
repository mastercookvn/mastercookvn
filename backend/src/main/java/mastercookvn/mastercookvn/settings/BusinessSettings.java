package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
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
	@jakarta.persistence.Column(insertable = false, updatable = false)
	private Long revision;

	@Embedded
	private PricingPolicy pricingPolicy = new PricingPolicy();

	@Embedded
	private BookingPolicy bookingPolicy = new BookingPolicy();

	@Embedded
	private OperationalPolicy operationalPolicy = new OperationalPolicy();

	@Column(precision = 18, scale = 8)
	private BigDecimal defaultEquipmentReserveRate;

	@ElementCollection
	@CollectionTable(name = "deposit_refund_tiers", joinColumns = @JoinColumn(name = "settings_id"))
	@MapKeyColumn(name = "minimum_days")
	@Column(name = "refund_rate", precision = 18, scale = 8)
	private Map<Integer, BigDecimal> depositRefundTiers = new HashMap<>();

	@Column(precision = 18, scale = 8)
	private BigDecimal compensationExemptLossRate;

	private int maximumFailedLoginAttempts;

	private OffsetDateTime effectiveAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "updated_by_id")
	private Account updatedBy;

	public BigDecimal getTargetFoodCost() {
		return pricingPolicy.getTargetFoodCost();
	}


	public BigDecimal getHolidaySurchargeRate() {
		return pricingPolicy.getHolidaySurchargeRate();
	}


	public void setHolidaySurchargeRate(BigDecimal value) {
		pricingPolicy.setHolidaySurchargeRate(value);
	}


	public BigDecimal getTetSurchargeRate() {
		return pricingPolicy.getTetSurchargeRate();
	}


	public void setTetSurchargeRate(BigDecimal value) {
		pricingPolicy.setTetSurchargeRate(value);
	}


	public void setTargetFoodCost(BigDecimal value) {
		pricingPolicy.setTargetFoodCost(value);
	}


	public BigDecimal getTaxRate() {
		return pricingPolicy.getTaxRate();
	}


	public void setTaxRate(BigDecimal value) {
		pricingPolicy.setTaxRate(value);
	}


	public int getRecommendedDishCount() {
		return pricingPolicy.getRecommendedDishCount();
	}


	public void setRecommendedDishCount(int value) {
		pricingPolicy.setRecommendedDishCount(value);
	}


	public BigDecimal getMinimumDepositRate() {
		return bookingPolicy.getMinimumDepositRate();
	}


	public void setMinimumDepositRate(BigDecimal value) {
		bookingPolicy.setMinimumDepositRate(value);
	}


	public BigDecimal getMaximumDepositRate() {
		return bookingPolicy.getMaximumDepositRate();
	}


	public void setMaximumDepositRate(BigDecimal value) {
		bookingPolicy.setMaximumDepositRate(value);
	}


	public int getQuotationValidityDays() {
		return bookingPolicy.getQuotationValidityDays();
	}


	public void setQuotationValidityDays(int value) {
		bookingPolicy.setQuotationValidityDays(value);
	}


	public int getTemporaryHoldHours() {
		return bookingPolicy.getTemporaryHoldHours();
	}


	public void setTemporaryHoldHours(int value) {
		bookingPolicy.setTemporaryHoldHours(value);
	}


	public int getQrValidityMinutes() {
		return bookingPolicy.getQrValidityMinutes();
	}


	public void setQrValidityMinutes(int value) {
		bookingPolicy.setQrValidityMinutes(value);
	}


	public int getMinimumAdvanceBookingDays() {
		return bookingPolicy.getMinimumAdvanceBookingDays();
	}


	public void setMinimumAdvanceBookingDays(int value) {
		bookingPolicy.setMinimumAdvanceBookingDays(value);
	}


	public int getMaximumAdvanceBookingDays() {
		return bookingPolicy.getMaximumAdvanceBookingDays();
	}


	public void setMaximumAdvanceBookingDays(int value) {
		bookingPolicy.setMaximumAdvanceBookingDays(value);
	}


	public int getMinimumServingTables() {
		return bookingPolicy.getMinimumServingTables();
	}


	public void setMinimumServingTables(int value) {
		bookingPolicy.setMinimumServingTables(value);
	}


	public int getDishChangeDeadlineDays() {
		return bookingPolicy.getDishChangeDeadlineDays();
	}


	public void setDishChangeDeadlineDays(int value) {
		bookingPolicy.setDishChangeDeadlineDays(value);
	}


	public int getTableChangeDeadlineDays() {
		return bookingPolicy.getTableChangeDeadlineDays();
	}


	public void setTableChangeDeadlineDays(int value) {
		bookingPolicy.setTableChangeDeadlineDays(value);
	}


	public BigDecimal getMaximumTableReductionRate() {
		return bookingPolicy.getMaximumTableReductionRate();
	}


	public void setMaximumTableReductionRate(BigDecimal value) {
		bookingPolicy.setMaximumTableReductionRate(value);
	}


	public BigDecimal getFreeDeliveryRadiusKm() {
		return pricingPolicy.getFreeDeliveryRadiusKm();
	}


	public void setFreeDeliveryRadiusKm(BigDecimal value) {
		pricingPolicy.setFreeDeliveryRadiusKm(value);
	}


	public BigDecimal getDeliveryFeePerKm() {
		return pricingPolicy.getDeliveryFeePerKm();
	}


	public void setDeliveryFeePerKm(BigDecimal value) {
		pricingPolicy.setDeliveryFeePerKm(value);
	}


	public BigDecimal getReferenceRadiusKm() {
		return pricingPolicy.getReferenceRadiusKm();
	}


	public void setReferenceRadiusKm(BigDecimal value) {
		pricingPolicy.setReferenceRadiusKm(value);
	}


	public int getStaffArrivalBeforeHours() {
		return operationalPolicy.getStaffArrivalBeforeHours();
	}


	public void setStaffArrivalBeforeHours(int value) {
		operationalPolicy.setStaffArrivalBeforeHours(value);
	}


	public int getEquipmentCleaningBufferHours() {
		return operationalPolicy.getEquipmentCleaningBufferHours();
	}


	public void setEquipmentCleaningBufferHours(int value) {
		operationalPolicy.setEquipmentCleaningBufferHours(value);
	}


	public int getMaximumWorkingHoursPerDay() {
		return operationalPolicy.getMaximumWorkingHoursPerDay();
	}


	public void setMaximumWorkingHoursPerDay(int value) {
		operationalPolicy.setMaximumWorkingHoursPerDay(value);
	}


	public int getMinimumRestHoursBetweenShifts() {
		return operationalPolicy.getMinimumRestHoursBetweenShifts();
	}


	public void setMinimumRestHoursBetweenShifts(int value) {
		operationalPolicy.setMinimumRestHoursBetweenShifts(value);
	}


	public int getSetupTablesPerServer() {
		return operationalPolicy.getSetupTablesPerServer();
	}


	public void setSetupTablesPerServer(int value) {
		operationalPolicy.setSetupTablesPerServer(value);
	}


	public int getServingTablesPerCook() {
		return operationalPolicy.getServingTablesPerCook();
	}


	public void setServingTablesPerCook(int value) {
		operationalPolicy.setServingTablesPerCook(value);
	}


	public int getMinimumCooks() {
		return operationalPolicy.getMinimumCooks();
	}


	public void setMinimumCooks(int value) {
		operationalPolicy.setMinimumCooks(value);
	}


	public int getDriversPerTenTables() {
		return operationalPolicy.getDriversPerTenTables();
	}


	public void setDriversPerTenTables(int value) {
		operationalPolicy.setDriversPerTenTables(value);
	}


	public BigDecimal getMoneyRoundingUnit() {
		return pricingPolicy.getMoneyRoundingUnit();
	}


	public void setMoneyRoundingUnit(BigDecimal value) {
		pricingPolicy.setMoneyRoundingUnit(value);
	}
}
