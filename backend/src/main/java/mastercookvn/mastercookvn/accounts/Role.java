package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

@Entity
@Table(name = "roles")
@Getter
@Setter
public class Role extends BaseEntity {
	@Enumerated(EnumType.STRING)
	private RoleCode code;

	private String name;
}
