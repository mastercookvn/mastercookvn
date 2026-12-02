package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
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
import mastercookvn.mastercookvn.persistence.DomainTypes.AddendumStatus;

@Entity
@Table(name = "addenda")
@Getter
@Setter
public class Addendum extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "contract_id")
	private Contract contract;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	private String number;

	private String type;

	@Column(columnDefinition = "text")
	private String contentBefore;

	@Column(columnDefinition = "text")
	private String contentAfter;

	@Column(precision = 24, scale = 0)
	private BigDecimal difference;

	@Column(precision = 24, scale = 0)
	private BigDecimal extraDeposit;

	@Enumerated(EnumType.STRING)
	private AddendumStatus status;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_id")
	private Account createdBy;

	private OffsetDateTime createdAt;
}
