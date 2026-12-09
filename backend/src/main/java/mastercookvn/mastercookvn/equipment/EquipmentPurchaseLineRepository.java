package mastercookvn.mastercookvn.equipment;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentPurchaseLineRepository extends EntityRepository<EquipmentPurchaseLine> {
	@Query("""
			select l from EquipmentPurchaseLine l
			where l.receipt.id in :receiptIds
			order by l.nameSnapshot, l.id
			""")
	List<EquipmentPurchaseLine> findByReceiptIds(@Param("receiptIds") Collection<UUID> receiptIds);
}
