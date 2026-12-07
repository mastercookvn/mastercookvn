package mastercookvn.mastercookvn.accounts;

import java.time.OffsetDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "refresh_sessions")
@Getter
@Setter
public class RefreshSession extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false)
	private Account account;

	@Column(nullable = false)
	private OffsetDateTime expiresAt;

	private OffsetDateTime revokedAt;
}
