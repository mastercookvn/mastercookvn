package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DishRepository extends EntityRepository<Dish> {
	@EntityGraph(attributePaths = {"category", "image"})
	@Query("""
			select d from Dish d
			where (:#{#filter.namePattern} is null or lower(d.name) like :#{#filter.namePattern} escape '\\')
				and (:#{#filter.categoryId} is null or d.category.id = :#{#filter.categoryId})
				and (:#{#filter.available} is null or d.available = :#{#filter.available})
				and (:#{#filter.categoryActive} is null or d.category.active = :#{#filter.categoryActive})
			""")
	Page<Dish> search(@Param("filter") DishSearch filter, Pageable pageable);

	record DishSearch(String namePattern, UUID categoryId, Boolean available, Boolean categoryActive) {
	}


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select d from Dish d where d.id = :id")
	Optional<Dish> findByIdForUpdate(@Param("id") UUID id);


	@Query("select distinct d.category.id from Dish d where d.id in :ids")
	List<UUID> findCategoryIdsByIdIn(@Param("ids") Collection<UUID> ids);


	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select d from Dish d join fetch d.category where d.id in :ids order by d.id")
	List<Dish> findWithCategoryForShareByIdIn(@Param("ids") Collection<UUID> ids);


	@Query("""
			select d from Dish d
			where exists (
				select 1 from RecipeLine line
				where line.dish = d and line.ingredient.id = :ingredientId
			)
			""")
	Page<Dish> findUsingIngredient(@Param("ingredientId") UUID ingredientId, Pageable pageable);
}
