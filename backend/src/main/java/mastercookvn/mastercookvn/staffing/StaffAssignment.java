package mastercookvn.mastercookvn.staffing;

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
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

@Entity
@Table(name = "staff_assignments")
@Getter
@Setter
public class StaffAssignment extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "staff_id")
	private Staff staff;

	@Enumerated(EnumType.STRING)
	private StaffPosition position;

	private String task;

	private OffsetDateTime startsAt;

	private OffsetDateTime endsAt;

	private String status;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assigned_by_id")
	private Account assignedBy;
}
