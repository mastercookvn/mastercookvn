package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DishCategoryRepository extends EntityRepository<DishCategory> {
	Page<DishCategory> findAll(Pageable pageable);


	Page<DishCategory> findByActive(boolean active, Pageable pageable);
}
