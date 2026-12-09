package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends EntityRepository<RefreshToken> {
	@Query("select t.session.account.id from RefreshToken t where t.tokenHash = :hash")
	Optional<UUID> findAccountId(String hash);


	@Query("select t.session.id from RefreshToken t where t.tokenHash = :hash")
	Optional<UUID> findSessionId(String hash);


	Optional<RefreshToken> findByTokenHash(String hash);
}
