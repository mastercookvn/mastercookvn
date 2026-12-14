package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentReservationRepository extends EntityRepository<EquipmentReservation> {
	List<EquipmentReservation> findByMealIdAndStatusNot(UUID mealId, EquipmentReservationStatus status);


	@Query("""
			select coalesce(sum(r.quantity), 0) from EquipmentReservation r
			where r.equipmentType.id = :equipmentTypeId
				and r.meal.id <> :mealId
				and r.issued = false
				and r.startsAt < :#{#window.endsAt} and r.endsAt > :#{#window.startsAt}
				and (r.status = mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus.CONFIRMED
					or (r.status = mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus.TEMPORARY
						and r.temporaryExpiresAt > :now))
			""")
	long quantityReservedByOtherMeals(@Param("equipmentTypeId") UUID equipmentTypeId, @Param("mealId") UUID mealId,
			@Param("window") ReservationWindow window, @Param("now") OffsetDateTime now);


	/**
	 * Quantities held by meals of other orders whose windows overlap the given window, per equipment type: confirmed
	 * holds and unexpired temporary holds, issued or not (issued stock is counted in use, not twice).
	 */
	@Query("""
			select new mastercookvn.mastercookvn.equipment.ReservedQuantity(r.equipmentType.id, sum(r.quantity))
			from EquipmentReservation r
			where r.meal.order.id <> :orderId
				and r.startsAt < :#{#window.endsAt} and r.endsAt > :#{#window.startsAt}
				and (r.status = mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus.CONFIRMED
					or (r.status = mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus.TEMPORARY
						and r.temporaryExpiresAt > :now))
			group by r.equipmentType.id
			""")
	List<ReservedQuantity> reservedByOtherOrders(@Param("orderId") UUID orderId,
			@Param("window") ReservationWindow window, @Param("now") OffsetDateTime now);
}
