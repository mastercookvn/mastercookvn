package mastercookvn.mastercookvn.inventory;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface InventoryLineRepository extends Repository<InventoryLine, UUID> {
	@Query("select l from InventoryLine l join fetch l.ingredient where l.period.id = :periodId")
	List<InventoryLine> findWithIngredientByPeriodId(@Param("periodId") UUID periodId);


	<S extends InventoryLine> S save(S line);
}
