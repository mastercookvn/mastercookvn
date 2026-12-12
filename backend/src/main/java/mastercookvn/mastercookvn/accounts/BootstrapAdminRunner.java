package mastercookvn.mastercookvn.accounts;

import java.nio.file.Path;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Profile("bootstrap-admin")
public class BootstrapAdminRunner implements ApplicationRunner {
	private final BootstrapAdminService service;

	private final Environment environment;

	public BootstrapAdminRunner(BootstrapAdminService service, Environment environment) {
		this.service = service;
		this.environment = environment;
	}


	@Override
	public void run(ApplicationArguments args) {
		if (args.getSourceArgs().length != 0 || environment.containsProperty("app.bootstrap.admin.password")) {
			throw new IllegalStateException(
					"Bootstrap accepts configuration through environment and a password file, not command-line arguments or plaintext password properties.");
		}
		String action = environment.getRequiredProperty("app.bootstrap.admin.action");
		String file = environment.getRequiredProperty("app.bootstrap.admin.password-file");
		switch (action) {
			case "provision" -> {
				String name = environment.getRequiredProperty("app.bootstrap.admin.display-name");
				String phone = environment.getRequiredProperty("app.bootstrap.admin.phone");
				service.provision(new BootstrapAdminService.ProvisionManager(name, phone,
						BootstrapPasswordFile.read(Path.of(file))));
			}
			case "recover" -> {
				UUID accountId;
				try {
					accountId = UUID.fromString(environment.getRequiredProperty("app.bootstrap.admin.account-id"));
				} catch (IllegalArgumentException exception) {
					throw new IllegalStateException("Bootstrap recovery requires a valid account ID.");
				}
				service.recover(
						new BootstrapAdminService.RecoverManager(accountId, BootstrapPasswordFile.read(Path.of(file))));
			}
			default -> throw new IllegalStateException("Bootstrap action must be provision or recover.");
		}
	}
}
