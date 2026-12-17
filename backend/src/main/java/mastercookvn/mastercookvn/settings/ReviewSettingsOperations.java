package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewSettingsOperations implements SettingsOperations {
	public BookingPolicyView policy() {
		throw new NotImplementedException();
	}


	public BusinessSettingsView settings() {
		throw new NotImplementedException();
	}


	public BusinessSettingsView update(BusinessSettingsInput request) {
		throw new NotImplementedException();
	}
}
