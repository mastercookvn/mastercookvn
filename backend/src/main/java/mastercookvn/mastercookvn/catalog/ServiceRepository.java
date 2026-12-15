package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServiceRepository extends EntityRepository<Service> {
	@Query("""
			select s from Service s
			where (:namePattern is null or lower(s.name) like :namePattern escape '\\')
				and (:active is null or s.active = :active)
			""")
	Page<Service> search(@Param("namePattern") String namePattern, @Param("active") Boolean active, Pageable pageable);


	List<Service> findByIdIn(Collection<UUID> ids);
}
