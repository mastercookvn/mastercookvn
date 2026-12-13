package mastercookvn.mastercookvn.inventory;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PriceProposalLineRepository extends Repository<PriceProposalLine, UUID> {
	@Query(value = """
			select l from PriceProposalLine l
			join fetch l.ingredient
			where l.batch.id = :batchId
				and (:processed is null or (case when l.status is null then false else true end) = :processed)
			""", countQuery = """
			select count(l) from PriceProposalLine l
			where l.batch.id = :batchId
				and (:processed is null or (case when l.status is null then false else true end) = :processed)
			""")
	Page<PriceProposalLine> search(@Param("batchId") UUID batchId, @Param("processed") Boolean processed,
			Pageable pageable);


	@Query("""
			select new mastercookvn.mastercookvn.inventory.PriceProposalLineCounts(
				l.batch.id, count(l), count(l.status))
			from PriceProposalLine l
			where l.batch.id in :batchIds
			group by l.batch.id
			""")
	List<PriceProposalLineCounts> countByBatchIdIn(@Param("batchIds") Collection<UUID> batchIds);


	Optional<PriceProposalLine> findById(UUID id);


	@Query("select l.batch.id from PriceProposalLine l where l.id = :id")
	Optional<UUID> findBatchIdById(@Param("id") UUID id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select l from PriceProposalLine l where l.id = :id")
	Optional<PriceProposalLine> findByIdForUpdate(@Param("id") UUID id);


	Optional<PriceProposalLine> findByDecisionIdempotencyKey(UUID decisionIdempotencyKey);


	<S extends PriceProposalLine> S save(S line);
}
