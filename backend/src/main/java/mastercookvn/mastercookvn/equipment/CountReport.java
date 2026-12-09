package mastercookvn.mastercookvn.equipment;

import java.time.OffsetDateTime;
import java.util.UUID;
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
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "count_reports")
@Getter
@Setter
public class CountReport extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id", unique = true)
	private EquipmentIssue issue;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "counted_by_id")
	private Account countedBy;

	private OffsetDateTime countedAt;

	@Enumerated(EnumType.STRING)
	private CountReportStatus status;

	private UUID idempotencyKey;

	private String notes;
}
