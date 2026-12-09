package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RefreshSessionRepository extends EntityRepository<RefreshSession> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from RefreshSession s where s.id = :id")
	Optional<RefreshSession> findForRotation(UUID id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from RefreshSession s where s.account.id = :accountId order by s.id")
	List<RefreshSession> findAllForRevocation(UUID accountId);
}
