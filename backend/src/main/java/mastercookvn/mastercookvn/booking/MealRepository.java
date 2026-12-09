package mastercookvn.mastercookvn.booking;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealRepository extends EntityRepository<Meal> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from Meal m where m.id = :id")
	Optional<Meal> findByIdForUpdate(@Param("id") UUID id);
}
