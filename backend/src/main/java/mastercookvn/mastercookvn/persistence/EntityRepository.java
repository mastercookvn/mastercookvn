package mastercookvn.mastercookvn.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface EntityRepository<T extends BaseEntity> extends Repository<T, UUID> {
	Optional<T> findById(UUID id);


	<S extends T> S save(S entity);
}
