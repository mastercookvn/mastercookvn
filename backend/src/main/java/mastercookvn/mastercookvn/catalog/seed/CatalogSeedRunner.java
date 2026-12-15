package mastercookvn.mastercookvn.catalog.seed;

import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;

public class CatalogSeedRunner implements ApplicationRunner {
	private final CatalogSeedLoader loader;

	private final ObjectProvider<CatalogSeedApplier> applier;

	private final Environment environment;

	public CatalogSeedRunner(CatalogSeedLoader loader, ObjectProvider<CatalogSeedApplier> applier,
			Environment environment) {
		this.loader = loader;
		this.applier = applier;
		this.environment = environment;
	}


	@Override
	public void run(ApplicationArguments args) {
		if (args.getSourceArgs().length != 0) {
			throw new IllegalStateException("seed-catalog không chấp nhận tham số dòng lệnh.");
		}
		ValidatedCatalogSeed seed;
		try {
			seed = loader.load();
		} catch (InvalidCatalogSeedException exception) {
			System.err.println("VALIDATION_FAILED");
			exception.issues().forEach(System.err::println);
			throw exception;
		}
		boolean apply = Boolean.parseBoolean(environment.getProperty("app.seed.catalog.apply", "false"));
		System.out.println("Dữ liệu demo; không phải bảng giá thương mại hoặc công thức được chuyên gia xác minh.");
		System.out.printf("mode=%s version=%s checksum=%s categories=%d dishes=%d ingredients=%d recipeLines=%d%n",
				apply ? "apply" : "dry-run", seed.version(), seed.checksum(), seed.counts().categories(),
				seed.counts().dishes(), seed.counts().ingredients(), seed.counts().recipeLines());
		if (apply) {
			System.out.println("target=" + safeTarget(environment.getProperty("spring.datasource.url", "")));
			System.out.println(applier.getObject().apply(seed).status());
		} else {
			System.out.println("VALIDATED");
			System.out.println("Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.");
		}
	}


	static String safeTarget(String jdbcUrl) {
		if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:postgresql://")) {
			return "[đã ẩn]";
		}
		try {
			var uri = new URI(jdbcUrl.substring("jdbc:".length()));
			var path = java.util.Objects.toString(uri.getRawPath(), "");
			if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawFragment() != null
					|| !path.matches("/[A-Za-z0-9_-]+")) {
				return "[đã ẩn]";
			}
			return uri.getHost() + ":" + (uri.getPort() == -1 ? 5432 : uri.getPort()) + path;
		} catch (URISyntaxException exception) {
			return "[đã ẩn]";
		}
	}
}
