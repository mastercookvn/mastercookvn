package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;

public interface MealServiceRepository extends EntityRepository<MealService> {
	@Query("select s from MealService s join fetch s.service where s.meal.id in :mealIds order by s.nameSnapshot, s.id")
	List<MealService> findByMealIdIn(Collection<UUID> mealIds);
}
