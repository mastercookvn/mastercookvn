package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryPeriodRepository extends EntityRepository<InventoryPeriod> {
	Optional<InventoryPeriod> findByMonth(YearMonth month);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from InventoryPeriod p where p.month = :month")
	Optional<InventoryPeriod> findByMonthForUpdate(@Param("month") YearMonth month);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from InventoryPeriod p where p.month > :month order by p.month")
	List<InventoryPeriod> findLaterForUpdate(@Param("month") YearMonth month);


	// Concurrent first writers of a month create exactly one draft row; the loser
	// waits and then sees it.
	@Modifying
	@Query(value = """
			insert into inventory_periods (id, version, month) values (:id, 0, :month)
			on conflict (month) do nothing
			""", nativeQuery = true)
	int insertDraftIfAbsent(@Param("id") UUID id, @Param("month") LocalDate month);


	boolean existsByMonthLessThan(YearMonth month);


	boolean existsByMonthGreaterThanAndStatus(YearMonth month, InventoryPeriodStatus status);


	Optional<InventoryPeriod> findByCloseIdempotencyKey(UUID closeIdempotencyKey);


	@Query("""
			select p from InventoryPeriod p
			where (:fromMonth is null or p.month >= :fromMonth)
				and (:toMonth is null or p.month <= :toMonth)
				and (:status is null or p.status = :status)
			""")
	Page<InventoryPeriod> search(@Param("fromMonth") YearMonth fromMonth, @Param("toMonth") YearMonth toMonth,
			@Param("status") InventoryPeriodStatus status, Pageable pageable);
}
