package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends EntityRepository<Order> {
	@Query("select o from Order o join fetch o.customer where o.id = :id")
	Optional<Order> findWithCustomerById(@Param("id") UUID id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findByIdForUpdate(@Param("id") UUID id);


	Optional<Order> findByIdempotencyKey(UUID idempotencyKey);


	Optional<Order> findByAcceptanceIdempotencyKey(UUID acceptanceIdempotencyKey);


	@Query(value = """
			select o from Order o join fetch o.customer customer
			where (:status is null or o.status = :status)
				and (:customerId is null or customer.id = :customerId)
				and (:pattern is null
					or lower(customer.name) like :pattern escape '\\'
					or customer.phone like :pattern escape '\\'
					or lower(o.code) like :pattern escape '\\')
				and ((:mealFrom is null and :mealBefore is null) or exists (
					select 1 from Meal m where m.order = o
						and (:mealFrom is null or m.startsAt >= :mealFrom)
						and (:mealBefore is null or m.startsAt < :mealBefore)))
			""", countQuery = """
			select count(o) from Order o join o.customer customer
			where (:status is null or o.status = :status)
				and (:customerId is null or customer.id = :customerId)
				and (:pattern is null
					or lower(customer.name) like :pattern escape '\\'
					or customer.phone like :pattern escape '\\'
					or lower(o.code) like :pattern escape '\\')
				and ((:mealFrom is null and :mealBefore is null) or exists (
					select 1 from Meal m where m.order = o
						and (:mealFrom is null or m.startsAt >= :mealFrom)
						and (:mealBefore is null or m.startsAt < :mealBefore)))
			""")
	Page<Order> search(@Param("status") OrderStatus status, @Param("customerId") UUID customerId,
			@Param("pattern") String pattern, @Param("mealFrom") OffsetDateTime mealFrom,
			@Param("mealBefore") OffsetDateTime mealBefore, Pageable pageable);


	@Query(value = "select nextval('order_code_seq')", nativeQuery = true)
	long nextCodeNumber();


	/**
	 * Serializes every change that reserves capacity (order acceptance) for the rest of the transaction, so two
	 * acceptances cannot both count the same free equipment or staff.
	 */
	@Query(value = "select count(*) from (select pg_advisory_xact_lock(:key)) capacity_lock", nativeQuery = true)
	long lockCapacity(@Param("key") long key);
}
