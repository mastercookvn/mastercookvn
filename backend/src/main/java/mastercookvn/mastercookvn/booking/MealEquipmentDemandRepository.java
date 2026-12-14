package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MealEquipmentDemandRepository extends Repository<MealEquipmentDemand, MealEquipmentDemand.Key> {
	@Query("select demand from MealEquipmentDemand demand where demand.meal.id in :mealIds")
	List<MealEquipmentDemand> findByMealIds(@Param("mealIds") Collection<UUID> mealIds);


	<S extends MealEquipmentDemand> S save(S demand);
}
