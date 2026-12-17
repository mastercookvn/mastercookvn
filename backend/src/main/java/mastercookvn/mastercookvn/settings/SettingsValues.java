package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

@Component
public class SettingsValues {
	private final BusinessDefaults configured;

	private final Validator validator;

	public SettingsValues(BusinessDefaults configured, Validator validator) {
		this.configured = configured;
		this.validator = validator;
	}


	public BusinessSettingsInput defaults() {
		return new BusinessSettingsInput(configured.targetFoodCost(), configured.taxRate(), 6, new BigDecimal("0.5"),
				BigDecimal.ONE, new BigDecimal("0.1"), 7, 24, 15, 3, 90, 1, 5, 3, new BigDecimal("0.15"),
				List.of(new RefundTier(30, BigDecimal.ONE), new RefundTier(15, new BigDecimal("0.5")),
						new RefundTier(0, BigDecimal.ZERO)),
				BigDecimal.TEN, new BigDecimal("15000"), new BigDecimal("20"), 3, 12, 12, 8, 3, 5, 2, 2,
				new BigDecimal("0.01"), configured.moneyRoundingUnit(), 5, new BigDecimal("0.10"),
				new BigDecimal("0.20"));
	}


	public void validate(BusinessSettingsInput input) {
		if (!validator.validate(input).isEmpty()) {
			throw new IllegalArgumentException("Tham số nghiệp vụ không hợp lệ.");
		}
		if (input.minimumDepositRate().compareTo(input.maximumDepositRate()) > 0
				|| input.minimumAdvanceBookingDays() > input.maximumAdvanceBookingDays()) {
			throw new IllegalArgumentException("Giới hạn tối thiểu không được vượt giới hạn tối đa.");
		}
		validateTiers(input.depositRefundTiers());
	}


	private static void validateTiers(List<RefundTier> tiers) {
		var sorted = new TreeMap<Integer, BigDecimal>();
		for (var tier : tiers) {
			if (sorted.put(tier.minimumDays(), tier.refundRate()) != null) {
				throw new IllegalArgumentException("Mốc hoàn cọc không được trùng nhau.");
			}
		}
		if (!sorted.containsKey(0)) {
			throw new IllegalArgumentException("Bảng hoàn cọc phải bao phủ từ ngày 0.");
		}
		BigDecimal previous = BigDecimal.ZERO;
		for (var rate : sorted.values()) {
			if (rate.compareTo(previous) < 0) {
				throw new IllegalArgumentException("Tỷ lệ hoàn không được giảm khi hủy sớm hơn.");
			}
			previous = rate;
		}
	}


	public BusinessSettingsInput input(BusinessSettings settings) {
		return new BusinessSettingsInput(settings.getTargetFoodCost(), settings.getTaxRate(),
				settings.getRecommendedDishCount(), settings.getMinimumDepositRate(), settings.getMaximumDepositRate(),
				settings.getDefaultEquipmentReserveRate(), settings.getQuotationValidityDays(),
				settings.getTemporaryHoldHours(), settings.getQrValidityMinutes(),
				settings.getMinimumAdvanceBookingDays(), settings.getMaximumAdvanceBookingDays(),
				settings.getMinimumServingTables(), settings.getDishChangeDeadlineDays(),
				settings.getTableChangeDeadlineDays(), settings.getMaximumTableReductionRate(),
				settings.getDepositRefundTiers().entrySet().stream()
						.map(entry -> new RefundTier(entry.getKey(), entry.getValue()))
						.sorted(Comparator.comparing(RefundTier::minimumDays).reversed()).toList(),
				settings.getFreeDeliveryRadiusKm(), settings.getDeliveryFeePerKm(), settings.getReferenceRadiusKm(),
				settings.getStaffArrivalBeforeHours(), settings.getEquipmentCleaningBufferHours(),
				settings.getMaximumWorkingHoursPerDay(), settings.getMinimumRestHoursBetweenShifts(),
				settings.getSetupTablesPerServer(), settings.getServingTablesPerCook(), settings.getMinimumCooks(),
				settings.getDriversPerTenTables(), settings.getCompensationExemptLossRate(),
				settings.getMoneyRoundingUnit(), settings.getMaximumFailedLoginAttempts(),
				settings.getHolidaySurchargeRate(), settings.getTetSurchargeRate());
	}


	public BusinessSettings entity(BusinessSettingsInput input) {
		var settings = new BusinessSettings();
		pricing(settings, input);
		booking(settings, input);
		operations(settings, input);
		input.depositRefundTiers()
				.forEach(tier -> settings.getDepositRefundTiers().put(tier.minimumDays(), tier.refundRate()));
		return settings;
	}


	private static void pricing(BusinessSettings settings, BusinessSettingsInput input) {
		settings.setTargetFoodCost(input.targetFoodCost());
		settings.setTaxRate(input.taxRate());
		settings.setRecommendedDishCount(input.recommendedDishCount());
		settings.setFreeDeliveryRadiusKm(input.freeDeliveryRadiusKm());
		settings.setDeliveryFeePerKm(input.deliveryFeePerKm());
		settings.setReferenceRadiusKm(input.referenceRadiusKm());
		settings.setMoneyRoundingUnit(input.moneyRoundingUnit());
		settings.setHolidaySurchargeRate(input.holidaySurchargeRate());
		settings.setTetSurchargeRate(input.tetSurchargeRate());
	}


	private static void booking(BusinessSettings settings, BusinessSettingsInput input) {
		settings.setMinimumDepositRate(input.minimumDepositRate());
		settings.setMaximumDepositRate(input.maximumDepositRate());
		settings.setQuotationValidityDays(input.quotationValidityDays());
		settings.setTemporaryHoldHours(input.temporaryHoldHours());
		settings.setQrValidityMinutes(input.qrValidityMinutes());
		settings.setMinimumAdvanceBookingDays(input.minimumAdvanceBookingDays());
		settings.setMaximumAdvanceBookingDays(input.maximumAdvanceBookingDays());
		settings.setMinimumServingTables(input.minimumServingTables());
		settings.setDishChangeDeadlineDays(input.dishChangeDeadlineDays());
		settings.setTableChangeDeadlineDays(input.tableChangeDeadlineDays());
		settings.setMaximumTableReductionRate(input.maximumTableReductionRate());
	}


	private static void operations(BusinessSettings settings, BusinessSettingsInput input) {
		settings.setDefaultEquipmentReserveRate(input.defaultEquipmentReserveRate());
		settings.setStaffArrivalBeforeHours(input.staffArrivalBeforeHours());
		settings.setEquipmentCleaningBufferHours(input.equipmentCleaningBufferHours());
		settings.setMaximumWorkingHoursPerDay(input.maximumWorkingHoursPerDay());
		settings.setMinimumRestHoursBetweenShifts(input.minimumRestHoursBetweenShifts());
		settings.setSetupTablesPerServer(input.setupTablesPerServer());
		settings.setServingTablesPerCook(input.servingTablesPerCook());
		settings.setMinimumCooks(input.minimumCooks());
		settings.setDriversPerTenTables(input.driversPerTenTables());
		settings.setCompensationExemptLossRate(input.compensationExemptLossRate());
		settings.setMaximumFailedLoginAttempts(input.maximumFailedLoginAttempts());
	}
}
