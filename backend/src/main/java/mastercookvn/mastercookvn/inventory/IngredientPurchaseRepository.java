package mastercookvn.mastercookvn.inventory;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientPurchaseRepository extends EntityRepository<IngredientPurchase> {
	@Query("""
			select p from IngredientPurchase p
			where (cast(:from as OffsetDateTime) is null or p.enteredAt >= :from)
				and (cast(:to as OffsetDateTime) is null or p.enteredAt < :to)
				and (:#{#filter.pattern} is null
					or lower(p.code) like :#{#filter.pattern} escape '\\'
					or lower(p.supplierName) like :#{#filter.pattern} escape '\\')
				and (:#{#filter.ingredientId} is null or exists (
					select 1 from IngredientPurchaseLine l where l.receipt = p
						and l.ingredient.id = :#{#filter.ingredientId}))
			""")
	Page<IngredientPurchase> search(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
			@Param("filter") PurchaseMatch filter, Pageable pageable);

	record PurchaseMatch(String pattern, UUID ingredientId) {
	}


	Optional<IngredientPurchase> findByIdempotencyKey(UUID idempotencyKey);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from IngredientPurchase p where p.id = :id")
	Optional<IngredientPurchase> findByIdForUpdate(@Param("id") UUID id);


	@Query("""
			select p.code from IngredientPurchase p
			where p.code like :prefix
			order by length(p.code) desc, p.code desc
			""")
	List<String> findCodesStartingWith(@Param("prefix") String prefix, Pageable pageable);
}
