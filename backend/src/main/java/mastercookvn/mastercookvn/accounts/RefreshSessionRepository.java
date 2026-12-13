package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;

public interface RefreshSessionRepository extends EntityRepository<RefreshSession> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from RefreshSession s where s.id = :id")
	Optional<RefreshSession> findForRotation(UUID id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from RefreshSession s where s.account.id = :accountId order by s.id")
	List<RefreshSession> findAllForRevocation(UUID accountId);


	@Query(value = """
			with candidates as materialized (
				select id from refresh_sessions
				where expires_at <= :now
				order by expires_at, id
				limit :batchSize
			)
			select s.* from refresh_sessions s
			join candidates c on c.id = s.id
			where s.expires_at <= :now
			order by s.id
			for update of s skip locked
			""", nativeQuery = true)
	List<RefreshSession> findExpiredForCleanup(OffsetDateTime now, int batchSize);


	@Modifying
	@Query("delete from RefreshSession s where s.id in :ids and s.expiresAt <= :now")
	int deleteExpiredFamilies(List<UUID> ids, OffsetDateTime now);
}
