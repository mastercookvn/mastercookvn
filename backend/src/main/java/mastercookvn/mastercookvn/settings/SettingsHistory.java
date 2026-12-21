package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

import mastercookvn.mastercookvn.application.BusinessClock;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SettingsHistory {
	private final BusinessSettingsRepository repository;

	private final SettingsValues values;

	private final SettingsActor actor;

	private final BusinessClock clock;

	public SettingsHistory(BusinessSettingsRepository repository, SettingsValues values, SettingsActor actor,
			BusinessClock clock) {
		this.repository = repository;
		this.values = values;
		this.actor = actor;
		this.clock = clock;
	}


	public BusinessSettings append(BusinessSettingsInput input) {
		actor.lockWrites();
		values.validate(input);
		var settings = values.entity(input);
		settings.setUpdatedBy(actor.current());
		settings.setEffectiveAt(clock.now());
		return repository.saveAndFlush(settings);
	}


	public BusinessSettingsView current() {
		return repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(clock.now())
				.map(this::view).orElseGet(() -> new BusinessSettingsView(values.defaults(), null, null));
	}


	public BusinessSettingsView view(BusinessSettings settings) {
		return new BusinessSettingsView(values.input(settings), settings.getEffectiveAt(),
				settings.getUpdatedBy().getId());
	}
}
