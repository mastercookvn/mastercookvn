package mastercookvn.mastercookvn.equipment;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface MealCompensationPriceRepository extends Repository<MealCompensationPrice, MealCompensationPrice.Key> {
	List<MealCompensationPrice> findByIdMealIdIn(Collection<UUID> mealIds);


	<S extends MealCompensationPrice> S save(S price);
}
