package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.*;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OperationsSeedStartupTest {
	@TempDir
	Path directory;

	@Test
	void invalidOperationsAbortApplyBeforeDatabaseConnection() throws Exception {
		assertInvalidResourceDoesNotConnect("\"ready\": 500", "\"ready\": 499", "equipment stock");
	}


	@Test
	void nulInOperationsTextAbortsApplyBeforeDatabaseConnection() throws Exception {
		assertInvalidResourceDoesNotConnect("\"Ghế tiệc\"", "\"Ghế tiệc\\u0000\"", "equipment identity");
	}


	private void assertInvalidResourceDoesNotConnect(String original, String replacement, String issue)
			throws Exception {
		var resource = directory.resolve("catalog-seed/v1/operations.json");
		Files.createDirectories(resource.getParent());
		String data = new String(new CatalogSeedLoader().bytes("operations.json"),
				java.nio.charset.StandardCharsets.UTF_8);
		String invalid = data.replace(original, replacement);
		assertThat(invalid).isNotEqualTo(data);
		Files.writeString(resource, invalid);
		try (var trap = new ServerSocket(0, 8, InetAddress.getLoopbackAddress())) {
			trap.setSoTimeout(250);
			String classpath = directory + System.getProperty("path.separator")
					+ System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
			var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
					"-Dspring.devtools.restart.enabled=false", "-cp", classpath,
					"mastercookvn.mastercookvn.MastercookvnApplication");
			builder.environment().keySet()
					.removeIf(key -> key.startsWith("SPRING_") || key.startsWith("APP_") || key.startsWith("JWT_")
							|| key.startsWith("AUTH_") || key.startsWith("STORAGE_") || key.startsWith("LOGGING_")
							|| key.startsWith("DB_") || key.startsWith("DATABASE_")
							|| List.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS").contains(key));
			builder.environment().put("SPRING_PROFILES_ACTIVE", "seed-catalog");
			builder.environment().put("APP_SEED_CATALOG_APPLY", "true");
			builder.environment().put("SPRING_DATASOURCE_URL",
					"jdbc:postgresql://localhost:" + trap.getLocalPort() + "/unreachable");
			Path output = directory.resolve("startup.log");
			builder.redirectErrorStream(true).redirectOutput(output.toFile());
			Process process = builder.start();
			try {
				assertThat(process.waitFor(Duration.ofSeconds(45).toMillis(), TimeUnit.MILLISECONDS)).isTrue();
				assertThat(process.exitValue()).isNotZero();
				assertThat(Files.readString(output)).contains("operations.json", issue);
				assertThatThrownBy(trap::accept).isInstanceOf(SocketTimeoutException.class);
			} finally {
				if (process.isAlive()) {
					process.destroyForcibly();
					assertThat(process.waitFor(5, TimeUnit.SECONDS)).isTrue();
				}
			}
		}
	}
}
