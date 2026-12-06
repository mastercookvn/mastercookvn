package mastercookvn.mastercookvn.accounts;

import java.time.OffsetDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
public class RefreshToken extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "session_id", nullable = false)
	private RefreshSession session;

	@Column(nullable = false, unique = true, length = 64)
	private String tokenHash;

	private OffsetDateTime consumedAt;
}
