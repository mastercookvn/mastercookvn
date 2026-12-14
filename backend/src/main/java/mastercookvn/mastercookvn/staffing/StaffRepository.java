package mastercookvn.mastercookvn.staffing;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StaffRepository extends EntityRepository<Staff> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Staff s where s.id = :id")
	Optional<Staff> findForUpdate(UUID id);


	@Query("""
			select new mastercookvn.mastercookvn.staffing.PositionCount(s.position, count(s))
			from Staff s
			where s.status = :status
			group by s.position
			""")
	List<PositionCount> countByPositionWithStatus(@Param("status") String status);
}
