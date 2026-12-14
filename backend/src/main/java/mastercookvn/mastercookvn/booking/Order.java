package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Formula;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class Order extends BaseEntity {
	private String code;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_id")
	private Account createdBy;

	@Enumerated(EnumType.STRING)
	private OrderChannel channel;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	private OffsetDateTime createdAt;

	private String rejectionReason;

	private String notes;

	private UUID idempotencyKey;

	private UUID acceptanceIdempotencyKey;

	private OffsetDateTime temporaryHoldExpiresAt;

	@Formula("(select min(m.starts_at) from meals m where m.order_id = id)")
	@Setter(AccessLevel.NONE)
	private OffsetDateTime firstMealAt;
}
