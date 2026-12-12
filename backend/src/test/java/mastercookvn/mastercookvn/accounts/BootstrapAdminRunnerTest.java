package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;

class BootstrapAdminRunnerTest {
	@TempDir
	Path directory;

	private final BootstrapAdminService service = mock(BootstrapAdminService.class);

	@Test
	void provisionsWithAnExactPasswordFromAnOwnerOnlyFile() throws Exception {
		Path file = secret(" new-password ");
		MockEnvironment environment = environment(file).withProperty("app.bootstrap.admin.action", "provision")
				.withProperty("app.bootstrap.admin.phone", "0900000001")
				.withProperty("app.bootstrap.admin.display-name", "Manager");
		new BootstrapAdminRunner(service, environment).run(new DefaultApplicationArguments());
		verify(service)
				.provision(new BootstrapAdminService.ProvisionManager("Manager", "0900000001", " new-password "));
	}


	@Test
	void recoversOnlyTheExplicitAccount() throws Exception {
		UUID id = UUID.randomUUID();
		MockEnvironment environment = environment(secret("new-password"))
				.withProperty("app.bootstrap.admin.action", "recover")
				.withProperty("app.bootstrap.admin.account-id", id.toString());
		new BootstrapAdminRunner(service, environment).run(new DefaultApplicationArguments());
		verify(service).recover(new BootstrapAdminService.RecoverManager(id, "new-password"));
	}


	@Test
	void rejectsArgumentsInsecureFilesAndMalformedInputBeforeCallingTheService() throws Exception {
		Path file = secret("secret-password");
		MockEnvironment environment = environment(file).withProperty("app.bootstrap.admin.action", "recover")
				.withProperty("app.bootstrap.admin.account-id", UUID.randomUUID().toString());
		BootstrapAdminRunner runner = new BootstrapAdminRunner(service, environment);
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments("--password=secret-password")))
				.isInstanceOf(IllegalStateException.class).hasMessageNotContaining("secret-password");
		Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--r--"));
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
				.isInstanceOf(IllegalStateException.class);
		Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
		Files.writeString(file, "x".repeat(4097));
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
				.isInstanceOf(IllegalStateException.class);
		verifyNoInteractions(service);
	}


	private MockEnvironment environment(Path file) {
		return new MockEnvironment().withProperty("app.bootstrap.admin.password-file", file.toString());
	}


	private Path secret(String password) throws Exception {
		Path file = directory.resolve("password");
		Files.writeString(file, password);
		Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
		return file;
	}
}
