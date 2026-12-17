package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile({"api", "bootstrap-admin"})
public class RefreshFamilyRevocation {
	private final RefreshSessionRepository families;

	private final Clock clock;

	public RefreshFamilyRevocation(RefreshSessionRepository families, Clock clock) {
		this.families = families;
		this.clock = clock;
	}


	public void revokeAll(UUID accountId) {
		OffsetDateTime now = OffsetDateTime.now(clock);
		for (RefreshSession family : families.findAllForRevocation(accountId)) {
			family.setRevokedAt(now);
			families.save(family);
		}
	}
}
