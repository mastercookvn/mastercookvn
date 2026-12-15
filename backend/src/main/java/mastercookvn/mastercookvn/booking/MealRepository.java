package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealRepository extends EntityRepository<Meal> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from Meal m where m.id = :id")
	Optional<Meal> findByIdForUpdate(@Param("id") UUID id);


	@Query("select m from Meal m join fetch m.order o join fetch o.customer where m.id = :id")
	Optional<Meal> findWithOrderById(@Param("id") UUID id);


	@Query("select m from Meal m where m.order.id in :orderIds order by m.startsAt, m.id")
	List<Meal> findByOrderIds(@Param("orderIds") Collection<UUID> orderIds);


	@Query("""
			select m from Meal m
			where m.startsAt >= :from and m.startsAt < :before
				and (:status is null or m.status = :status)
			""")
	Page<Meal> search(@Param("from") OffsetDateTime from, @Param("before") OffsetDateTime before,
			@Param("status") MealStatus status, Pageable pageable);


	/**
	 * Meals of other orders that hold staff capacity and run between the given bounds: confirmed and in-progress
	 * meals, and planned meals of accepted orders whose temporary hold has not expired.
	 */
	@Query("""
			select m from Meal m join m.order o
			where o.id <> :orderId
				and m.startsAt < :startsBefore and m.endsAt > :endsAfter
				and (m.status in (
						mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.CONFIRMED,
						mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.PREPARING,
						mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.SERVING)
					or (m.status = mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.PLANNED
						and o.status = mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus.ACCEPTED
						and o.temporaryHoldExpiresAt > :now))
			""")
	List<Meal> findHoldingStaffBetween(@Param("orderId") UUID orderId,
			@Param("startsBefore") OffsetDateTime startsBefore, @Param("endsAfter") OffsetDateTime endsAfter,
			@Param("now") OffsetDateTime now);
}
