package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.MealPrice;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Read-only view of booking data needed to close an inventory period. */
public interface MealRevenueRepository extends Repository<MealPrice, UUID> {
	@Query("""
			select coalesce(sum(p.dishAmount), 0) from MealPrice p
			where p.meal.startsAt >= :from and p.meal.startsAt < :to and p.meal.status in :served
			""")
	BigDecimal sumDishAmount(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
			@Param("served") Collection<MealStatus> served);


	@Query("""
			select count(m) from Meal m
			where m.startsAt >= :from and m.startsAt < :to
				and (m.status in :unfinished
					or (m.status in :served and not exists (select 1 from MealPrice p where p.meal = m)))
			""")
	long countBlockingMeals(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
			@Param("served") Collection<MealStatus> served, @Param("unfinished") Collection<MealStatus> unfinished);
}
