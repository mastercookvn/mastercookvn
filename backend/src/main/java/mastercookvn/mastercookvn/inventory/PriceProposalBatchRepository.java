package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceProposalBatchRepository extends EntityRepository<PriceProposalBatch> {
	Optional<PriceProposalBatch> findByMonth(YearMonth month);


	Page<PriceProposalBatch> findAll(Pageable pageable);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from PriceProposalBatch b where b.id = :id")
	Optional<PriceProposalBatch> findByIdForUpdate(@Param("id") UUID id);


	// The unique month makes the scheduled run and the on-demand command create at most one batch.
	@Modifying
	@Query(value = """
			insert into price_proposal_batches
				(id, version, month, calculation_at, from_date, to_date, created_at, source, status)
			values (:id, 0, :month, :calculationAt, :fromDate, :toDate, :createdAt, :source, 'OPEN')
			on conflict (month) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("id") UUID id, @Param("month") LocalDate month,
			@Param("calculationAt") OffsetDateTime calculationAt, @Param("fromDate") OffsetDateTime fromDate,
			@Param("toDate") OffsetDateTime toDate, @Param("createdAt") OffsetDateTime createdAt,
			@Param("source") String source);
}
