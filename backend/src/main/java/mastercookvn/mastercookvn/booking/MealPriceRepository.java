package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealPriceRepository extends EntityRepository<MealPrice> {
	Optional<MealPrice> findByMealId(UUID mealId);


	List<MealPrice> findByMealIdIn(Collection<UUID> mealIds);


	@Query("""
			select new mastercookvn.mastercookvn.booking.OrderValue(price.meal.order.id, sum(price.total))
			from MealPrice price
			where price.meal.order.id in :orderIds
				and price.meal.status <> mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.CANCELLED
			group by price.meal.order.id
			""")
	List<OrderValue> currentOrderValues(@Param("orderIds") Collection<UUID> orderIds);


	@Query("""
			select new mastercookvn.mastercookvn.booking.OrderValue(price.meal.order.id, sum(price.total))
			from MealPrice price
			where price.meal.order.id in :orderIds
			group by price.meal.order.id
			""")
	List<OrderValue> orderValues(@Param("orderIds") Collection<UUID> orderIds);
}
