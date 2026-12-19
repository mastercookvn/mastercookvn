package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.booking.Order;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;

@Entity
@Table(name = "contracts")
@Getter
@Setter
public class Contract extends BaseEntity {
	private String number;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", unique = true)
	private Order order;

	@Column(columnDefinition = "text")
	private String contentSnapshot;

	@Column(precision = 24, scale = 0)
	private BigDecimal totalValue;

	private OffsetDateTime issuedAt;

	private OffsetDateTime depositDeadline;

	private OffsetDateTime quotationValidUntil;

	@Column(precision = 24, scale = 0)
	private BigDecimal requiredDeposit;

	@ManyToOne(fetch = FetchType.LAZY)
	private Account issuedBy;

	@Enumerated(EnumType.STRING)
	private ContractStatus status;
}
