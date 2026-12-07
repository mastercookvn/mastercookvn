package mastercookvn.mastercookvn.security;

import java.io.Serializable;
import java.security.Principal;
import java.util.UUID;

public record AccountPrincipal(UUID accountId) implements Principal, Serializable {
	@Override
	public String getName() {
		return accountId.toString();
	}
}
