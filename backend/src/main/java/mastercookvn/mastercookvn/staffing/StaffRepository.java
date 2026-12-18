package mastercookvn.mastercookvn.staffing;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffType;

public interface StaffRepository extends EntityRepository<Staff> {
	Staff saveAndFlush(Staff staff);


	@Query("""
			select s from Staff s
			where (:#{#filter.pattern} is null
				or lower(s.name) like :#{#filter.pattern} escape '\\'
				or s.phone like :#{#filter.pattern} escape '\\')
				and (:#{#filter.position} is null or s.position = :#{#filter.position})
				and (:#{#filter.type} is null or s.type = :#{#filter.type})
				and (:#{#filter.status} is null or s.status = :#{#filter.status})
			""")
	Page<Staff> search(@Param("filter") StaffSearch filter, Pageable pageable);

	record StaffSearch(String pattern, StaffPosition position, StaffType type, String status) {
	}

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Staff s where s.id = :id")
	Optional<Staff> findForUpdate(UUID id);
}
