package mastercookvn.mastercookvn.settings;

import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

@Service
public class SettingsService {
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
