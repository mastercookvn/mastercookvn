package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;

public interface MealPriceRepository extends EntityRepository<MealPrice> {
	@Query("select p from MealPrice p where p.meal.id in :mealIds")
	List<MealPrice> findByMealIdIn(Collection<UUID> mealIds);
}
