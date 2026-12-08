package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RecipeLineRepository extends Repository<RecipeLine, RecipeLine.Key> {
	@Query("""
			select line from RecipeLine line
			join fetch line.ingredient
			where line.dish.id in :dishIds
			order by line.ingredient.name, line.ingredient.id
			""")
	List<RecipeLine> findWithIngredientByDishIdIn(@Param("dishIds") Collection<UUID> dishIds);


	@Query("select line.ingredient.id from RecipeLine line where line.dish.id = :dishId")
	List<UUID> findIngredientIdsByDishId(@Param("dishId") UUID dishId);


	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from RecipeLine line where line.dish.id = :dishId")
	void deleteByDishId(@Param("dishId") UUID dishId);


	<S extends RecipeLine> S save(S line);
}
