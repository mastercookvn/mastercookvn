package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

public record AccountRoleCode(UUID accountId, RoleCode code) {
}
