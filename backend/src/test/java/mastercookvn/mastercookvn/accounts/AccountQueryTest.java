package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

class AccountQueryTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final CustomerRepository customers = mock(CustomerRepository.class);

	private final AccountService service = new AccountService(accounts, customers,
			mock(AccountAdministrationGuard.class), mock(StaffRepository.class), mock(PasswordEncoder.class),
			mock(AccountSecurityAudit.class), mock(TokenLifecycleService.class), mock(CurrentAccount.class));

	@Test
	void accountQueriesAreBoundedAndCollectMultipleRolesWithoutDuplicateAccounts() {
		UUID id = UUID.randomUUID();
		Account account = spy(new Account());
		doReturn(id).when(account).getId();
		account.setStatus(Account.ACTIVE_STATUS);
		account.setDisplayName("Nhân viên");
		account.setPhone("0901234567");
		when(accounts.search(any(), any(), any(), any(), any())).thenAnswer(
				invocation -> new PageImpl<>(List.of(account), invocation.getArgument(4, Pageable.class), 21));
		when(accounts.findRoleCodesByAccountIds(List.of(id))).thenReturn(
				List.of(new AccountRoleCode(id, RoleCode.CONSULTANT), new AccountRoleCode(id, RoleCode.ACCOUNTANT)));

		var result = service.accounts(" Nhân ", Role.CONSULTANT, false, new PageQuery(null, null, null));
		ArgumentCaptor<Pageable> paging = ArgumentCaptor.forClass(Pageable.class);
		verify(accounts).search(eq("%nhân%"), eq(RoleCode.CONSULTANT), eq(false), eq(Account.ACTIVE_STATUS),
				paging.capture());
		assertThat(paging.getValue().getPageNumber()).isZero();
		assertThat(paging.getValue().getPageSize()).isEqualTo(20);
		assertThat(paging.getValue().getSort().stream().map(order -> order.getProperty()).toList())
				.containsExactly("displayName", "id");
		assertThat(result.items()).hasSize(1);
		assertThat(result.items().getFirst().roles()).containsExactlyInAnyOrder(Role.CONSULTANT, Role.ACCOUNTANT);
		assertThat(result.totalElements()).isEqualTo(21);
		verify(accounts, never()).findRoleCodes(any());
	}


	@Test
	void customerQueriesUseCanonicalPhoneAndAllowlistedStableSorting() {
		when(customers.search(any(), any(), any())).thenAnswer(
				invocation -> new PageImpl<Customer>(List.of(), invocation.getArgument(2, Pageable.class), 0));
		service.customers("An", "+84 (901) 234-567", new PageQuery(2, 100, "phone,desc"));
		ArgumentCaptor<Pageable> paging = ArgumentCaptor.forClass(Pageable.class);
		verify(customers).search(eq("%an%"), eq("0901234567"), paging.capture());
		assertThat(paging.getValue().getPageNumber()).isEqualTo(2);
		assertThat(paging.getValue().getPageSize()).isEqualTo(100);
		assertThat(paging.getValue().getSort().getOrderFor("phone").isDescending()).isTrue();
		assertThat(paging.getValue().getSort().getOrderFor("id")).isNotNull();
	}


	@Test
	void unsupportedSortFieldsAreRejectedBeforeQueryingRepositories() {
		assertThatThrownBy(() -> service.accounts(null, null, null, new PageQuery(0, 20, "passwordHash")))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
		assertThatThrownBy(() -> service.customers(null, null, new PageQuery(0, 20, "notes")))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
		verifyNoInteractions(accounts, customers);
	}
}
