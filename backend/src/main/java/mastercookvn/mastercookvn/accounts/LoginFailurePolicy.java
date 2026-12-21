package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.OffsetDateTime;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Lazy
@Profile("api")
public class LoginFailurePolicy {
	private static final int DEFAULT_MAXIMUM_FAILURES = 5;

	private final BusinessSettingsRepository settings;

	private final Clock clock;

	public LoginFailurePolicy(BusinessSettingsRepository settings, Clock clock) {
		this.settings = settings;
		this.clock = clock;
	}


	public int maximumFailures() {
		int maximumFailures = settings
				.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(OffsetDateTime.now(clock))
				.map(policy -> policy.getMaximumFailedLoginAttempts()).orElse(DEFAULT_MAXIMUM_FAILURES);
		if (maximumFailures < 1) {
			throw new IllegalStateException("Invalid failed-login policy");
		}
		return maximumFailures;
	}
}
