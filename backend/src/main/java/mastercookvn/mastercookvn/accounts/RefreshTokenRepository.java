package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.UUID;
import java.util.List;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;

public interface RefreshTokenRepository extends EntityRepository<RefreshToken> {
	@Query("select t.session.account.id from RefreshToken t where t.tokenHash = :hash")
	Optional<UUID> findAccountId(String hash);


	@Query("select t.session.id from RefreshToken t where t.tokenHash = :hash")
	Optional<UUID> findSessionId(String hash);


	Optional<RefreshToken> findByTokenHash(String hash);


	@Modifying
	@Query("delete from RefreshToken t where t.session.id in :ids")
	int deleteForFamilies(List<UUID> ids);
}
