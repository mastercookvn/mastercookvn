package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;

public interface MealDishRepository extends EntityRepository<MealDish> {
	@Query("select d from MealDish d join fetch d.dish where d.meal.id in :mealIds order by d.dishNameSnapshot, d.id")
	List<MealDish> findByMealIdIn(Collection<UUID> mealIds);
}
