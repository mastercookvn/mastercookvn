package mastercookvn.mastercookvn.settings;

import mastercookvn.mastercookvn.application.BusinessClock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** The booking rules in effect now. */
@Component
public class BookingSettings {
	private final ObjectProvider<BusinessSettingsRepository> settings;

	private final BusinessClock clock;

	// Provider: the DB-free api-review profile has no repository.
	public BookingSettings(ObjectProvider<BusinessSettingsRepository> settings, BusinessClock clock) {
		this.settings = settings;
		this.clock = clock;
	}


	public BookingRules current() {
		BusinessSettingsRepository repository = settings.getIfAvailable();
		if (repository == null) {
			return BookingRules.defaults();
		}
		return new BookingRules(
				repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(clock.now()).orElse(null));
	}
}
