package mastercookvn.mastercookvn.catalog;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuSetRepository extends EntityRepository<MenuSet> {
	@Query("""
			select m from MenuSet m
			where (:namePattern is null or lower(m.name) like :namePattern escape '\\')
				and (:available is null or m.available = :available)
			""")
	Page<MenuSet> search(@Param("namePattern") String namePattern, @Param("available") Boolean available,
			Pageable pageable);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from MenuSet m where m.id = :id")
	Optional<MenuSet> findByIdForUpdate(@Param("id") UUID id);


	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update MenuSet m set m.available = false, m.version = m.version + 1
			where m.available = true and exists (
				select 1 from MenuSetDish item
				where item.menuSet = m and item.dish.id = :dishId
			)
			""")
	int deactivateContainingDish(@Param("dishId") UUID dishId);


	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update MenuSet m set m.available = false, m.version = m.version + 1
			where m.available = true and exists (
				select 1 from MenuSetDish item
				where item.menuSet = m and item.dish.category.id = :categoryId
			)
			""")
	int deactivateContainingCategory(@Param("categoryId") UUID categoryId);
}
