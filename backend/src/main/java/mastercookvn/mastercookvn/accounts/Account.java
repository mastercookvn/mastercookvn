package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.staffing.Staff;

@Entity
@Table(name = "accounts")
@Getter
@Setter
public class Account extends BaseEntity {
	public static final String ACTIVE_STATUS = "ACTIVE";

	public static final String LOCKED_STATUS = "LOCKED";

	private String phone;

	private String passwordHash;

	private String displayName;

	private String status;

	private int failedLoginAttempts;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id", unique = true)
	private Customer customer;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "staff_id", unique = true)
	private Staff staff;
}
