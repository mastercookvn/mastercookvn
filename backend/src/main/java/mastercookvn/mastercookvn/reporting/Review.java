package mastercookvn.mastercookvn.reporting;

import java.time.OffsetDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "reviews")
@Getter
@Setter
public class Review extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	private int rating;

	private String comment;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "entered_by_id")
	private Account enteredBy;

	private OffsetDateTime enteredAt;
}
