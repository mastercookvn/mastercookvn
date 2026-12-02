package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus;

@Entity
@Table(name = "equipment_reservations")
@Getter
@Setter
public class EquipmentReservation extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "equipment_type_id")
	private EquipmentType equipmentType;

	private int quantity;

	private OffsetDateTime startsAt;

	private OffsetDateTime endsAt;

	@Enumerated(EnumType.STRING)
	private EquipmentReservationStatus status;

	private OffsetDateTime temporaryExpiresAt;

	private boolean issued;
}
