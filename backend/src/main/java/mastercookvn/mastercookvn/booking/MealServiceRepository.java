package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Service lines of meals (the {@link MealService} entity, not an application service). */
public interface MealServiceRepository extends EntityRepository<MealService> {
	@Query("select line from MealService line where line.meal.id in :mealIds order by line.nameSnapshot, line.id")
	List<MealService> findByMealIds(@Param("mealIds") Collection<UUID> mealIds);
}
