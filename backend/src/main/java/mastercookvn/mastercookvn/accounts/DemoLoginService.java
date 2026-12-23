package mastercookvn.mastercookvn.accounts;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
@EnableConfigurationProperties(DemoLoginProperties.class)
public class DemoLoginService {
	private final DemoLoginProperties properties;

	private final AccountRepository accounts;

	private final TokenLifecycleService tokens;

	public DemoLoginService(DemoLoginProperties properties, AccountRepository accounts, TokenLifecycleService tokens) {
		this.properties = properties;
		this.accounts = accounts;
		this.tokens = tokens;
	}


	public List<Role> roles() {
		return Arrays.stream(Role.values()).filter(properties.accounts()::containsKey).toList();
	}


	@Transactional
	public AccountDtos.LoginTokens signIn(Role role) {
		UUID accountId = properties.accounts().get(role);
		if (accountId == null) {
			throw new DemoRoleNotConfiguredException();
		}
		Account account = accounts.findForUpdate(accountId).orElseThrow(DemoAccountUnavailableException::new);
		if (!Account.ACTIVE_STATUS.equals(account.getStatus())
				|| !accounts.findRoleCodes(accountId).contains(RoleCode.valueOf(role.name()))) {
			throw new DemoAccountUnavailableException();
		}
		return tokens.issue(accountId);
	}
}
