package mastercookvn.mastercookvn.accounts;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

/**
 * The signed-in account, its linked customer profile (if any) and its roles, used to scope records to their owner.
 */
public record Requester(UUID accountId, UUID customerId, Set<RoleCode> roles) {
	public Requester {
		roles = Set.copyOf(roles);
	}


	/** Holds a staff role; branch managers inherit every staff role. */
	public boolean isInternal() {
		return roles.stream().anyMatch(role -> role != RoleCode.CUSTOMER);
	}


	public boolean hasAnyRole(RoleCode... wanted) {
		return roles.contains(RoleCode.BRANCH_MANAGER) || Arrays.stream(wanted).anyMatch(roles::contains);
	}


	/** Internal staff see every customer's records; a customer sees only records of the linked profile. */
	public boolean canSeeCustomer(UUID ownerCustomerId) {
		return isInternal() || customerId != null && customerId.equals(ownerCustomerId);
	}
}
