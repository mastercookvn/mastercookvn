package mastercookvn.mastercookvn.settings;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.settings.SettingsDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "03. Business settings")
public class SettingsController {
	private final SettingsOperations service;

	public SettingsController(SettingsOperations service) {
		this.service = service;
	}


	@GetMapping("/booking-policy")
	@Operation(summary = "Get the current booking policy", description = "Only exposes settings customers need for estimates, bookings, and cancellations. Internal security and food cost settings are excluded.")
	@ApiAccess(rules = "UC-DT-01; UC-DM-07; BR03; BR04; BR08–BR10")
	public BookingPolicyView policy() {
		return service.policy();
	}


	@GetMapping("/operational-policy")
	@Operation(operationId = "operationalPolicy", summary = "Get effective staffing and equipment count settings")
	@ApiAccess(value = {HR_MANAGER, STOREKEEPER}, rules = "UC-NS-02; UC-KHO-07; BR12; BR13")
	public OperationalPolicyView operationalPolicy() {
		return service.operationalPolicy();
	}


	@GetMapping("/business-settings")
	@Operation(summary = "Get business and pricing settings")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-07; TS01–TS29")
	public BusinessSettingsView settings() {
		return service.settings();
	}


	@PutMapping("/business-settings")
	@Operation(summary = "Update business settings", description = "Business validation checks minimum/maximum bounds and complete, unique refund tiers. Changes apply from the time they are saved and do not alter existing commitments. Holiday rates are configurable; the holiday date list is fixed.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-07; BR04; BR06–BR10; BR12; TS01–TS29")
	public BusinessSettingsView update(@Valid @RequestBody BusinessSettingsInput request) {
		return service.update(request);
	}


	@PostMapping("/business-settings/food-cost-acceptances/{month}")
	@Operation(summary = "Accept a closed period's actual food cost as the current target", description = "Manager action effective immediately. Retains all other settings and issued commitments. Reopening the source marks provenance outdated without reverting the applied target.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-07; BR06")
	public TargetFoodCostAcceptanceView acceptFoodCostSuggestion(@PathVariable String month,
			@RequestHeader("Idempotency-Key") java.util.UUID key) {
		return service.acceptFoodCostSuggestion(month, key);
	}


	@GetMapping("/business-settings/food-cost-acceptances/{id}")
	@Operation(summary = "Get food cost target acceptance provenance")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-07; BR06")
	public TargetFoodCostAcceptanceView foodCostAcceptance(@PathVariable java.util.UUID id) {
		return service.foodCostAcceptance(id);
	}
}
