package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

public interface SettingsOperations {
	SettingsDtos.TargetFoodCostAcceptanceView acceptFoodCostSuggestion(String month, java.util.UUID key);


	SettingsDtos.TargetFoodCostAcceptanceView foodCostAcceptance(java.util.UUID id);


	BookingPolicyView policy();


	OperationalPolicyView operationalPolicy();


	BusinessSettingsView settings();


	BusinessSettingsView update(BusinessSettingsInput request);
}
