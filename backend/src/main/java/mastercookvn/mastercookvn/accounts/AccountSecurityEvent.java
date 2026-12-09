package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "account_security_events")
@Getter
@Setter
public class AccountSecurityEvent extends BaseEntity {
	@Column(nullable = false)
	private OffsetDateTime occurredAt;

	private UUID actorId;

	@Column(nullable = false)
	private UUID subjectId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private AccountSecurityAudit.Action action;
}
