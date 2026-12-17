package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

public interface SettingsOperations {
	BookingPolicyView policy();


	BusinessSettingsView settings();


	BusinessSettingsView update(BusinessSettingsInput request);
}
