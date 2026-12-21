package mastercookvn.mastercookvn.settings;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface BusinessSettingsRepository extends EntityRepository<BusinessSettings> {
	BusinessSettings saveAndFlush(BusinessSettings settings);


	Optional<BusinessSettings> findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(
			OffsetDateTime now);
}
