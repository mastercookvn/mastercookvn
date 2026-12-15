package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Resolves the signed-in account into a {@link Requester}. Roles are reread from the database. */
@Component
@Profile("!api-review")
public class RequesterLookup {
	private final CurrentAccount currentAccount;

	private final AccountRepository accountRepository;

	// Lazy: contexts without a database or a signed-in account source still start.
	@Lazy
	public RequesterLookup(CurrentAccount currentAccount, AccountRepository accountRepository) {
		this.currentAccount = currentAccount;
		this.accountRepository = accountRepository;
	}


	public Requester current() {
		UUID accountId = currentAccount.requireAccountId();
		Account account = accountRepository.findById(accountId).orElseThrow(InvalidCredentialsException::new);
		UUID customerId = account.getCustomer() == null ? null : account.getCustomer().getId();
		return new Requester(accountId, customerId, accountRepository.findRoleCodes(accountId));
	}
}
