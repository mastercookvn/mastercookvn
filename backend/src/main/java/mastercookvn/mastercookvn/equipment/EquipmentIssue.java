package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;

@Entity
@Table(name = "equipment_issues")
@Getter
@Setter
public class EquipmentIssue extends BaseEntity {
	private String code;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issued_by_id")
	private Account issuedBy;

	private OffsetDateTime issuedAt;

	@Enumerated(EnumType.STRING)
	private EquipmentIssueStatus status;
}
