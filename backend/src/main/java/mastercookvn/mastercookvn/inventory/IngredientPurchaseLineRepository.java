package mastercookvn.mastercookvn.inventory;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface IngredientPurchaseLineRepository extends Repository<IngredientPurchaseLine, UUID> {
	@Query("""
			select l from IngredientPurchaseLine l
			join fetch l.ingredient i
			where l.receipt.id in :receiptIds
			order by i.name, l.id
			""")
	List<IngredientPurchaseLine> findWithIngredientByReceiptIdIn(@Param("receiptIds") Collection<UUID> receiptIds);


	@Query("""
			select l from IngredientPurchaseLine l
			join fetch l.ingredient
			join fetch l.receipt r
			where r.enteredAt >= :from and r.enteredAt < :to
			""")
	List<IngredientPurchaseLine> findEnteredBetween(@Param("from") OffsetDateTime from,
			@Param("to") OffsetDateTime to);


	@Modifying(flushAutomatically = true)
	@Query("delete from IngredientPurchaseLine l where l.receipt.id = :receiptId")
	void deleteByReceiptId(@Param("receiptId") UUID receiptId);


	<S extends IngredientPurchaseLine> S save(S line);
}
