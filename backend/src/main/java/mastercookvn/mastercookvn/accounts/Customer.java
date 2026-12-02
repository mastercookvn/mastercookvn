package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "customers")
@Getter
@Setter
public class Customer extends BaseEntity {
	private String name;

	private String phone;

	private String contactAddress;

	private String notes;
}
