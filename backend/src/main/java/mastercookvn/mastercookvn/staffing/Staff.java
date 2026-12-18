package mastercookvn.mastercookvn.staffing;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffType;

@Entity
@Table(name = "staff")
@Getter
@Setter
public class Staff extends BaseEntity {
	public static final String ACTIVE_STATUS = "ACTIVE";

	public static final String INACTIVE_STATUS = "INACTIVE";

	private String name;

	private String phone;

	@Enumerated(EnumType.STRING)
	private StaffType type;

	@Enumerated(EnumType.STRING)
	private StaffPosition position;

	private String status;
}
