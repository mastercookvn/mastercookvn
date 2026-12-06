package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DishRepository extends EntityRepository<Dish> {
	@Query("""
			select d from Dish d
			where (:namePattern is null or lower(d.name) like :namePattern escape '\\')
				and (:categoryId is null or d.category.id = :categoryId)
				and (:available is null or d.available = :available)
			""")
	Page<Dish> search(@Param("namePattern") String namePattern, @Param("categoryId") UUID categoryId,
			@Param("available") Boolean available, Pageable pageable);


	List<Dish> findByIdIn(Collection<UUID> ids);


	@Query("""
			select d from Dish d
			where exists (
				select 1 from RecipeLine line
				where line.dish = d and line.ingredient.id = :ingredientId
			)
			""")
	Page<Dish> findUsingIngredient(@Param("ingredientId") UUID ingredientId, Pageable pageable);
}
