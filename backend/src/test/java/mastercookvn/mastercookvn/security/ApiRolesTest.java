package mastercookvn.mastercookvn.security;

import java.util.List;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;
import static org.assertj.core.api.Assertions.*;

class ApiRolesTest {
	private UsernamePasswordAuthenticationToken auth(String... authorities) {
		return UsernamePasswordAuthenticationToken.authenticated("account", null,
				Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList());
	}


	@Test
	void managerInheritsEveryInternalRoleButNotCustomer() {
		for (var role : values()) {
			assertThat(ApiRoles.allows(auth("ROLE_BRANCH_MANAGER"), new Role[]{role})).as(role.name())
					.isEqualTo(role != CUSTOMER);
		}
	}


	@Test
	void roleUnionUsesAnyMatchAndUnknownAuthoritiesDoNotGrantAccess() {
		assertThat(ApiRoles.allows(auth("ROLE_STOREKEEPER", "ROLE_CONSULTANT"), new Role[]{CONSULTANT})).isTrue();
		assertThat(ApiRoles.allows(auth("BRANCH_MANAGER", "ROLE_UNKNOWN"), new Role[]{CONSULTANT})).isFalse();
	}


	@Test
	void publicAccessDoesNotRequireAuthentication() {
		assertThat(ApiRoles.allows(null, new Role[]{})).isTrue();
	}


	@Test
	void anonymousOrUnauthenticatedTokensCannotGrantRoles() {
		var authorities = List.of(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER"));
		assertThat(ApiRoles.allows(new AnonymousAuthenticationToken("key", "anonymous", authorities),
				new Role[]{BRANCH_MANAGER})).isFalse();
		assertThat(ApiRoles.allows(UsernamePasswordAuthenticationToken.unauthenticated("manager", "secret"),
				new Role[]{BRANCH_MANAGER})).isFalse();
	}


	@Test
	void complexAuthorityWithoutRoleNameCannotGrantAccess() {
		var authentication = UsernamePasswordAuthenticationToken.authenticated("account", null,
				List.of((org.springframework.security.core.GrantedAuthority) () -> null));
		assertThat(ApiRoles.allows(authentication, new Role[]{BRANCH_MANAGER})).isFalse();
	}
}
