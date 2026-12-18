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
	private final BusinessSettingsRepository repository;

	private final SettingsValues values;

	private final SettingsActor actor;

	private final BusinessClock clock;

	public SettingsService(@Lazy BusinessSettingsRepository repository, SettingsValues values,
			@Lazy SettingsActor actor, BusinessClock clock) {
		this.repository = repository;
		this.values = values;
		this.actor = actor;
		this.clock = clock;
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
	public BusinessSettingsView settings() {
		requireManager();
		return currentSnapshot();
	}


	@Transactional
	public BusinessSettingsView update(BusinessSettingsInput request) {
		requireManager();
		values.validate(request);
		var settings = values.entity(request);
		settings.setUpdatedBy(actor.current());
		settings.setEffectiveAt(clock.now());
		repository.save(settings);
		return new BusinessSettingsView(values.input(settings), settings.getEffectiveAt(),
				settings.getUpdatedBy().getId());
	}


	@Transactional(readOnly = true)
	public BusinessSettingsView currentSnapshot() {
		return repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(clock.now())
				.map(settings -> new BusinessSettingsView(values.input(settings), settings.getEffectiveAt(),
						settings.getUpdatedBy().getId()))
				.orElseGet(() -> new BusinessSettingsView(values.defaults(), null, null));
	}


	private static void requireManager() {
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.BRANCH_MANAGER})) {
			throw new AccessDeniedException("Chỉ quản lý cơ sở được quản lý tham số nghiệp vụ.");
		}
	}
}
