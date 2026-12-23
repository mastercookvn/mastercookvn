package mastercookvn.mastercookvn.accounts;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DemoLoginServiceTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final TokenLifecycleService tokens = mock(TokenLifecycleService.class);

	private final UUID accountId = UUID.randomUUID();

	private final DemoLoginService service = new DemoLoginService(
			new DemoLoginProperties(Map.of(Role.CUSTOMER, accountId)), accounts, tokens);

	@Test
	void listsOnlyExplicitlyConfiguredRoles() {
		assertThat(service.roles()).containsExactly(Role.CUSTOMER);
		assertThat(new DemoLoginService(new DemoLoginProperties(null), accounts, tokens).roles()).isEmpty();
	}


	@Test
	void missingMappingDoesNotChooseAnotherAccount() {
		assertThatThrownBy(() -> service.signIn(Role.BRANCH_MANAGER)).isInstanceOf(ApplicationException.class)
				.hasMessage("Vai trò demo chưa được cấu hình.");
		verifyNoInteractions(accounts, tokens);
	}


	@Test
	void missingAccountCannotSignIn() {
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.signIn(Role.CUSTOMER)).isInstanceOf(ApplicationException.class);
		verifyNoInteractions(tokens);
	}


	@Test
	void lockedAccountCannotSignIn() {
		Account account = new Account();
		account.setStatus(Account.LOCKED_STATUS);
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		assertThatThrownBy(() -> service.signIn(Role.CUSTOMER)).isInstanceOf(ApplicationException.class);
		verifyNoInteractions(tokens);
	}


	@Test
	void selectedRoleMustStillBeAssignedToTheAccount() {
		Account account = new Account();
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		assertThatThrownBy(() -> service.signIn(Role.CUSTOMER)).isInstanceOf(ApplicationException.class);
		verifyNoInteractions(tokens);
	}


	@Test
	void issuesNormalTokensAfterLockingAndCheckingActualRole() {
		Account account = new Account();
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
		var expected = new AccountDtos.LoginTokens("access", AccountDtos.TokenType.Bearer, 900, "refresh", null);
		when(tokens.issue(accountId)).thenReturn(expected);
		assertThat(service.signIn(Role.CUSTOMER)).isSameAs(expected);
		var order = inOrder(accounts, tokens);
		order.verify(accounts).findForUpdate(accountId);
		order.verify(accounts).findRoleCodes(accountId);
		order.verify(tokens).issue(accountId);
	}
}
