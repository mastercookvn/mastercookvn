package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;

public interface SiteSurveyRepository extends EntityRepository<SiteSurvey> {
	Optional<SiteSurvey> findByMealId(UUID mealId);


	List<SiteSurvey> findByMealIdIn(Collection<UUID> mealIds);
}
