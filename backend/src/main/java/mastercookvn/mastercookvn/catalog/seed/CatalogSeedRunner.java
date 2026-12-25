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

	private final CatalogSeedInputs inputs;

	public CatalogSeedRunner(CatalogSeedLoader loader, ObjectProvider<CatalogSeedApplier> applier,
			Environment environment) {
		this(loader, applier, environment, null);
	}


	CatalogSeedRunner(CatalogSeedLoader loader, ObjectProvider<CatalogSeedApplier> applier, Environment environment,
			CatalogSeedInputs inputs) {
		this.loader = loader;
		this.applier = applier;
		this.environment = environment;
		this.inputs = inputs;
	}


	@Override
	public void run(ApplicationArguments args) {
		if (args.getSourceArgs().length != 0) {
			throw new IllegalStateException("seed-catalog không chấp nhận tham số dòng lệnh.");
		}
		var loaded = load();
		boolean apply = Boolean.parseBoolean(environment.getProperty("app.seed.catalog.apply", "false"));
		printSummary(loaded, apply);
		if (apply) {
			applySeed(loaded);
		} else {
			System.out.println("VALIDATED");
			System.out.println("Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.");
		}
	}


	private Loaded load() {
		try {
			var seed = inputs == null ? loader.load() : inputs.catalog();
			var operations = inputs == null ? loader.loadOperations() : inputs.operations();
			var foodCost = inputs == null ? loader.loadFoodCost(seed) : inputs.foodCost();
			var showcase = inputs == null ? loader.loadShowcase(seed, operations) : inputs.showcase();
			return new Loaded(seed, operations, foodCost, showcase);
		} catch (InvalidCatalogSeedException exception) {
			System.err.println("VALIDATION_FAILED");
			exception.issues().forEach(System.err::println);
			throw exception;
		}
	}


	private static void printShowcase(ShowcaseSeed showcase) {
		System.out.printf(
				"showcaseVersion=%s checksum=%s menuSets=%d equipment=%d staff=%d services=%d orders=%d meals=%d%n",
				showcase.version(), showcase.checksum(), showcase.menuSets().size(),
				showcase.operations().equipment().size(), showcase.operations().staff().size(),
				showcase.operations().services().size(), showcase.orders().size(),
				showcase.orders().stream().mapToInt(order -> order.meals().size()).sum());
	}


	private static void printSummary(Loaded loaded, boolean apply) {
		var seed = loaded.catalog();
		var operations = loaded.operations();
		var foodCost = loaded.foodCost();
		System.out.println(
				"Dữ liệu demo; số lượng và giá không có tính thương mại, công thức chưa được chuyên gia xác minh.");
		System.out.printf("mode=%s version=%s checksum=%s categories=%d dishes=%d ingredients=%d recipeLines=%d%n",
				apply ? "apply" : "dry-run", seed.version(), seed.checksum(), seed.counts().categories(),
				seed.counts().dishes(), seed.counts().ingredients(), seed.counts().recipeLines());
		System.out.printf("operationsVersion=%s checksum=%s equipment=%d staff=%d services=%d%n", operations.version(),
				operations.checksum(), operations.equipment().size(), operations.staff().size(),
				operations.services().size());
		System.out.printf("foodCostVersion=%s checksum=%s purchases=%d periods=%d meals=%d proposalLines=%d%n",
				foodCost.version(), foodCost.checksum(), foodCost.purchases().size(), foodCost.periods().size(),
				foodCost.orders().stream().mapToInt(order -> order.meals().size()).sum(),
				foodCost.proposal().lines().size());
		printShowcase(loaded.showcase());
	}


	private void applySeed(Loaded loaded) {
		System.out.println("target=" + safeTarget(environment.getProperty("spring.datasource.url", "")));
		var selection = CatalogSeedSelection.parse(environment.getProperty(CatalogSeedSelection.PROPERTY));
		var writer = applier.getObject();
		var result = selection.includesAnyBase()
				? writer.apply(loaded.catalog(), loaded.operations(), loaded.foodCost(), selection)
				: CatalogSeedApplier.ApplyResult.skipped();
		System.out.printf("catalog=%s operations=%s foodCost=%s%n", result.catalog(), result.operations(),
				result.foodCost());
		var showcase = selection.includes(CatalogSeedSelection.Part.SHOWCASE)
				? writer.applyShowcase(loaded.showcase())
				: CatalogSeedResult.Status.SKIPPED;
		System.out.printf("showcase=%s%n", showcase);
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

	private record Loaded(ValidatedCatalogSeed catalog, OperationsSeed operations, FoodCostSeed foodCost,
			ShowcaseSeed showcase) {
	}
}
