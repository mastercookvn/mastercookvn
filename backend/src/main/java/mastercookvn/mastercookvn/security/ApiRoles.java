package mastercookvn.mastercookvn.security;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;

public final class ApiRoles {
	private ApiRoles() {
	}


	public static Set<Role> effectiveRoles(Role[] required) {
		EnumSet<Role> roles = EnumSet.noneOf(Role.class);
		roles.addAll(Arrays.asList(required));
		if (roles.stream().anyMatch(role -> role != Role.CUSTOMER)) {
			roles.add(Role.BRANCH_MANAGER);
		}
		return Set.copyOf(roles);
	}


	public static boolean allows(Authentication authentication, Role[] required) {
		if (required.length == 0) {
			return true;
		}
		if (!new AuthenticationTrustResolverImpl().isAuthenticated(authentication)) {
			return false;
		}
		Set<Role> roles = effectiveRoles(required);
		return authentication.getAuthorities().stream().anyMatch(
				authority -> roles.stream().anyMatch(role -> ("ROLE_" + role.name()).equals(authority.getAuthority())));
	}
}
