package mastercookvn.mastercookvn.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MenuSetDishRepository extends Repository<MenuSetDish, MenuSetDish.Key> {
	@Query("""
			select item from MenuSetDish item
			join fetch item.dish dish
			left join fetch dish.image
			where item.menuSet.id in :menuSetIds
			order by item.sortOrder
			""")
	List<MenuSetDish> findWithDishByMenuSetIdIn(@Param("menuSetIds") Collection<UUID> menuSetIds);


	@Query("""
			select item from MenuSetDish item
			join fetch item.menuSet
			where item.dish.id = :dishId
			order by item.menuSet.name, item.menuSet.id
			""")
	List<MenuSetDish> findWithMenuSetByDishId(@Param("dishId") UUID dishId);


	@Query("select item.dish.id from MenuSetDish item where item.menuSet.id = :menuSetId")
	List<UUID> findDishIdsByMenuSetId(@Param("menuSetId") UUID menuSetId);


	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from MenuSetDish item where item.menuSet.id = :menuSetId")
	void deleteByMenuSetId(@Param("menuSetId") UUID menuSetId);


	<S extends MenuSetDish> S save(S item);
}
