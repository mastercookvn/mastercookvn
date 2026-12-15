package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealDishRepository extends EntityRepository<MealDish> {
	@Query("select line from MealDish line where line.meal.id in :mealIds order by line.dishNameSnapshot, line.id")
	List<MealDish> findByMealIds(@Param("mealIds") Collection<UUID> mealIds);
}
