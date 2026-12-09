package mastercookvn.mastercookvn.accounts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class BranchManagerBootstrapRunner implements ApplicationRunner {
	private static final Logger log = LoggerFactory.getLogger(BranchManagerBootstrapRunner.class);

	private final BranchManagerBootstrap bootstrap;

	private final String phone;

	private final String password;

	private final String displayName;

	// Lazy: the DB-free api test contexts start without repository beans and
	// without bootstrap settings.
	public BranchManagerBootstrapRunner(@Lazy BranchManagerBootstrap bootstrap,
			@Value("${app.bootstrap.branch-manager.phone:}") String phone,
			@Value("${app.bootstrap.branch-manager.password:}") String password,
			@Value("${app.bootstrap.branch-manager.display-name:Quản lý cơ sở}") String displayName) {
		this.bootstrap = bootstrap;
		this.phone = phone;
		this.password = password;
		this.displayName = displayName;
	}


	@Override
	public void run(ApplicationArguments arguments) {
		if (phone.isBlank() && password.isBlank()) {
			return;
		}
		if (phone.isBlank() || password.isBlank()) {
			throw new IllegalStateException(
					"Both app.bootstrap.branch-manager.phone and app.bootstrap.branch-manager.password are required");
		}
		if (bootstrap.createIfAbsent(phone, password, displayName)) {
			log.info("Created the initial branch manager account");
		} else {
			log.info("A branch manager already exists; the bootstrap settings were ignored");
		}
	}
}
