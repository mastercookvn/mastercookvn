package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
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

public interface DishCategoryRepository extends EntityRepository<DishCategory> {
	Page<DishCategory> findAll(Pageable pageable);


	Page<DishCategory> findByActive(boolean active, Pageable pageable);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from DishCategory c where c.id = :id")
	Optional<DishCategory> findByIdForUpdate(@Param("id") UUID id);


	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from DishCategory c where c.id = :id")
	Optional<DishCategory> findByIdForShare(@Param("id") UUID id);


	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from DishCategory c where c.id in :ids order by c.id")
	List<DishCategory> findForShareByIdIn(@Param("ids") Collection<UUID> ids);
}
