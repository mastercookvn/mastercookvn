package mastercookvn.mastercookvn.equipment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentTypeRepository extends EntityRepository<EquipmentType> {
	@Query("""
			select t from EquipmentType t
			where (:namePattern is null or lower(t.name) like :namePattern escape '\\')
				and (:active is null or t.active = :active)
			""")
	Page<EquipmentType> search(@Param("namePattern") String namePattern, @Param("active") Boolean active,
			Pageable pageable);


	@Query("""
			select t from EquipmentType t
			where (:namePattern is null or lower(t.name) like :namePattern escape '\\')
				and (:belowMinimum is null
					or (:belowMinimum = true and t.ready < t.minimum)
					or (:belowMinimum = false and t.ready >= t.minimum))
			""")
	Page<EquipmentType> searchStock(@Param("namePattern") String namePattern,
			@Param("belowMinimum") Boolean belowMinimum, Pageable pageable);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from EquipmentType t where t.id = :id")
	Optional<EquipmentType> findByIdForUpdate(@Param("id") UUID id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from EquipmentType t where t.id in :ids order by t.id")
	List<EquipmentType> findAllByIdForUpdate(@Param("ids") Collection<UUID> ids);


	List<EquipmentType> findByIdIn(Collection<UUID> ids);


	@Query("select t from EquipmentType t where t.active = true or t.id in :ids order by t.name, t.id")
	List<EquipmentType> findActiveOrIdIn(@Param("ids") Collection<UUID> ids);
}
