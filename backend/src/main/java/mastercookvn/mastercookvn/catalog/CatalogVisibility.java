package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.security.core.context.SecurityContextHolder;

final class CatalogVisibility {
	private CatalogVisibility() {
	}


	static Boolean visibleState(Boolean requested) {
		if (viewerIsManager()) {
			return requested;
		}
		if (Boolean.FALSE.equals(requested)) {
			throw new InactiveCatalogFilterForbiddenException();
		}
		return Boolean.TRUE;
	}


	static boolean viewerIsManager() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.BRANCH_MANAGER});
	}


	static boolean isServing(Dish dish) {
		return dish.isAvailable() && dish.getCategory().isActive();
	}
}
