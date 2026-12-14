package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.Map;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.catalog.MenuSet;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

@Entity
@Table(name = "meals")
@Getter
@Setter
public class Meal extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id")
	private Order order;

	private String eventType;

	private String address;

	private OffsetDateTime startsAt;

	private OffsetDateTime endsAt;

	private OffsetDateTime equipmentStartsAt;

	private OffsetDateTime equipmentEndsAt;

	private int originalServingTables;

	private int servingTables;

	private int setupTables;

	private int setupChairs;

	@ElementCollection
	@CollectionTable(name = "meal_planned_staff", joinColumns = @JoinColumn(name = "meal_id"))
	@MapKeyColumn(name = "position")
	@MapKeyEnumerated(EnumType.STRING)
	@Column(name = "quantity")
	private Map<StaffPosition, Integer> plannedStaffByPosition = new EnumMap<>(StaffPosition.class);

	private String contactName;

	private String contactPhone;

	@Enumerated(EnumType.STRING)
	private MealStatus status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "status_updated_by_id")
	private Account statusUpdatedBy;

	private OffsetDateTime statusUpdatedAt;

	private String notes;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "menu_set_id")
	private MenuSet menuSet;
}
