package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
}
