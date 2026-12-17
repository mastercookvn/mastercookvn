package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class AccountSelfService {
	private final CurrentAccount actor;

	private final AccountRegistrationService registration;

	private final AccountPasswordService passwords;

	private final AccountLoginService login;

	public AccountSelfService(CurrentAccount actor, AccountRegistrationService registration,
			AccountPasswordService passwords, AccountLoginService login) {
		this.actor = actor;
		this.registration = registration;
		this.passwords = passwords;
		this.login = login;
	}


	public UUID register(RegisterCustomer request) {
		if (actor.accountId().isPresent()) {
			throw new AlreadyAuthenticatedException();
		}
		return registration.register(request);
	}


	public AccountView current() {
		return login.current(actor.requireAccountId());
	}


	public void changePassword(ChangePassword request) {
		passwords.change(actor.requireAccountId(), request);
	}
}
