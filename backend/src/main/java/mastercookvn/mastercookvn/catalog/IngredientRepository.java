package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientRepository extends EntityRepository<Ingredient> {
	@Query("""
			select i from Ingredient i
			where (:namePattern is null or lower(i.name) like :namePattern escape '\\')
				and (:active is null or i.active = :active)
			""")
	Page<Ingredient> search(@Param("namePattern") String namePattern, @Param("active") Boolean active,
			Pageable pageable);


	List<Ingredient> findByIdIn(Collection<UUID> ids);


	List<Ingredient> findByActiveTrue();


	List<Ingredient> findByActiveTrueOrIdIn(Collection<UUID> ids);
}
