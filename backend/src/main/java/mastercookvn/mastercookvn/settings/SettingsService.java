package mastercookvn.mastercookvn.settings;

import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import mastercookvn.mastercookvn.application.BusinessClock;
import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class SettingsService implements SettingsOperations {
	private final SettingsHistory history;

	private final FoodCostAcceptances acceptances;

	public SettingsService(@Lazy SettingsHistory history, @Lazy FoodCostAcceptances acceptances) {
		this.history = history;
		this.acceptances = acceptances;
	}


	@Transactional(readOnly = true)
	public BookingPolicyView policy() {
		var input = currentSnapshot().values();
		return new BookingPolicyView(10, input.recommendedDishCount(), input.minimumAdvanceBookingDays(),
				input.maximumAdvanceBookingDays(), input.minimumServingTables(), input.minimumDepositRate(),
				input.maximumDepositRate(), input.depositRefundTiers(), input.dishChangeDeadlineDays(),
				input.tableChangeDeadlineDays(), input.maximumTableReductionRate(), input.taxRate(),
				input.moneyRoundingUnit(), input.freeDeliveryRadiusKm(), input.deliveryFeePerKm(),
				input.referenceRadiusKm(), input.temporaryHoldHours(), input.quotationValidityDays(),
				input.holidaySurchargeRate(), input.tetSurchargeRate());
	}


	@Transactional(readOnly = true)
	public OperationalPolicyView operationalPolicy() {
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(),
				new Role[]{Role.HR_MANAGER, Role.STOREKEEPER})) {
			throw new AccessDeniedException("Bạn không có quyền xem tham số vận hành bữa.");
		}
		var input = currentSnapshot().values();
		return new OperationalPolicyView(input.staffArrivalBeforeHours(), input.maximumWorkingHoursPerDay(),
				input.minimumRestHoursBetweenShifts(), input.setupTablesPerServer(), input.servingTablesPerCook(),
				input.minimumCooks(), input.driversPerTenTables(), input.compensationExemptLossRate());
	}


	@Transactional(readOnly = true)
	public BusinessSettingsView settings() {
		requireManager();
		return currentSnapshot();
	}


	@Transactional
	public BusinessSettingsView update(BusinessSettingsInput request) {
		requireManager();
		return history.view(history.append(request));
	}


	@Transactional(readOnly = true)
	public BusinessSettingsView currentSnapshot() {
		return history.current();
	}


	@Transactional
	public TargetFoodCostAcceptanceView acceptFoodCostSuggestion(String month, java.util.UUID key) {
		requireManager();
		return acceptances.accept(month, key);
	}


	@Transactional(readOnly = true)
	public TargetFoodCostAcceptanceView foodCostAcceptance(java.util.UUID id) {
		requireManager();
		return acceptances.read(id);
	}


	private static void requireManager() {
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.BRANCH_MANAGER})) {
			throw new AccessDeniedException("Chỉ quản lý cơ sở được quản lý tham số nghiệp vụ.");
		}
	}
}
