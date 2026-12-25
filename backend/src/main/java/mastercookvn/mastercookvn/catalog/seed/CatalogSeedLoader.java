package mastercookvn.mastercookvn.catalog.seed;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.*;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class CatalogSeedLoader {
	private static final String BASE = "catalog-seed/v1/";

	private static final JsonMapper JSON = JsonMapper.builder()
			.enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS,
					DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
			.build();

	private final ClassLoader classLoader;

	public CatalogSeedLoader() {
		this(CatalogSeedLoader.class.getClassLoader());
	}


	CatalogSeedLoader(ClassLoader classLoader) {
		this.classLoader = java.util.Objects.requireNonNull(classLoader);
	}


	public ValidatedCatalogSeed load() {
		return new CatalogSeedValidator().validate(readDataset());
	}


	public OperationsSeed loadOperations() {
		return OperationsSeed.load(this);
	}


	public FoodCostSeed loadFoodCost(ValidatedCatalogSeed catalog) {
		return FoodCostSeed.load(this, catalog);
	}


	public ShowcaseSeed loadShowcase(ValidatedCatalogSeed catalog, OperationsSeed operations) {
		return ShowcaseSeed.load(this, catalog, operations);
	}


	CatalogSeedDataset readDataset() {
		byte[] manifestBytes = bytes("manifest.json");
		byte[] catalogBytes = bytes("catalog.json");
		byte[] provenanceBytes = bytes("provenance.json");
		var evidence = new HashEvidence(sha256(catalogBytes), sha256(provenanceBytes));
		Manifest manifest = manifest(parse("manifest.json", manifestBytes));
		List<String> issues = new ArrayList<>();
		checkHash(issues, "catalog.json [$] catalogSha256", manifest.catalogSha256(), evidence.catalogSha256());
		checkHash(issues, "provenance.json [$] provenanceSha256", manifest.provenanceSha256(),
				evidence.provenanceSha256());
		checkHash(issues, "manifest.json [$] datasetChecksum", manifest.datasetChecksum(),
				checksum(evidence.catalogSha256(), evidence.provenanceSha256()));
		if (!issues.isEmpty()) {
			throw new InvalidCatalogSeedException(issues);
		}
		return CatalogSeedDataset.builder().manifest(manifest).catalog(catalog(parse("catalog.json", catalogBytes)))
				.provenance(provenance(parse("provenance.json", provenanceBytes))).hashes(evidence).build();
	}


	static String checksum(String catalog, String provenance) {
		return sha256(("catalog-v1\n" + catalog + "\n" + provenance + "\n").getBytes(StandardCharsets.UTF_8));
	}


	static String sha256(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 unavailable", exception);
		}
	}


	private static void checkHash(List<String> issues, String location, String expected, String actual) {
		if (!actual.equals(expected)) {
			issues.add(location + ": raw-byte sha256 mismatch");
		}
	}


	byte[] bytes(String resource) {
		try (var stream = classLoader.getResourceAsStream(BASE + resource)) {
			if (stream == null) {
				throw new InvalidCatalogSeedException(List.of(resource + " [$] resource: missing classpath resource"));
			}
			return stream.readAllBytes();
		} catch (IOException exception) {
			throw new InvalidCatalogSeedException(List.of(resource + " [$] resource: unable to read"), exception);
		}
	}


	static Cursor parse(String resource, byte[] bytes) {
		try {
			return new Cursor(resource, "$", JSON.readTree(bytes));
		} catch (tools.jackson.core.JacksonException exception) {
			throw new InvalidCatalogSeedException(List.of(resource + " [$] json: malformed JSON"), exception);
		}
	}


	private static Manifest manifest(Cursor value) {
		value.fields("family", "version", "sourceSha256", "sourceRowCount", "catalogSha256", "provenanceSha256",
				"datasetChecksum", "counts");
		Cursor counts = value.child("counts");
		counts.fields("categories", "ingredients", "dishes", "recipeLines");
		return Manifest.builder().family(value.text("family")).version(value.text("version"))
				.sourceSha256(value.text("sourceSha256")).sourceRowCount(value.integer("sourceRowCount"))
				.catalogSha256(value.text("catalogSha256")).provenanceSha256(value.text("provenanceSha256"))
				.datasetChecksum(value.text("datasetChecksum"))
				.counts(Counts.builder().categories(counts.integer("categories"))
						.ingredients(counts.integer("ingredients")).dishes(counts.integer("dishes"))
						.recipeLines(counts.integer("recipeLines")).build())
				.build();
	}


	private static Catalog catalog(Cursor value) {
		value.fields("categories", "ingredients", "dishes");
		return new Catalog(value.list("categories", CatalogSeedLoader::category),
				value.list("ingredients", CatalogSeedLoader::ingredient),
				value.list("dishes", CatalogSeedLoader::dish));
	}


	private static Category category(Cursor value) {
		value.fields("key", "name", "sortOrder", "active");
		return Category.builder().key(value.text("key")).name(value.text("name")).sortOrder(value.integer("sortOrder"))
				.active(value.bool("active")).build();
	}


	private static Ingredient ingredient(Cursor value) {
		value.fields("key", "name", "standardUnit", "currentPrice", "active");
		return Ingredient.builder().key(value.text("key")).name(value.text("name"))
				.standardUnit(value.text("standardUnit")).currentPrice(value.decimal("currentPrice"))
				.active(value.bool("active")).build();
	}


	private static Dish dish(Cursor value) {
		value.fields("key", "categoryKey", "name", "description", "externalImageUrl", "standardPrice", "available",
				"recipe");
		return Dish.builder().key(value.text("key")).categoryKey(value.text("categoryKey")).name(value.text("name"))
				.description(value.nullableText("description")).externalImageUrl(value.nullableText("externalImageUrl"))
				.standardPrice(value.decimal("standardPrice")).available(value.bool("available"))
				.recipe(value.list("recipe", CatalogSeedLoader::line)).build();
	}


	private static RecipeLine line(Cursor value) {
		value.fields("ingredientKey", "standardQuantity");
		return new RecipeLine(value.text("ingredientKey"), value.decimal("standardQuantity"));
	}


	private static Provenance provenance(Cursor value) {
		value.fields("sourceFile", "sourceSha256", "sourceRowCount", "sourceHeaders", "rows", "ingredientDecisions",
				"pricePolicy");
		return Provenance.builder().sourceFile(value.text("sourceFile")).sourceSha256(value.text("sourceSha256"))
				.sourceRowCount(value.integer("sourceRowCount"))
				.sourceHeaders(value.list("sourceHeaders", Cursor::text))
				.rows(value.list("rows", CatalogSeedLoader::sourceRow))
				.ingredientDecisions(value.list("ingredientDecisions", CatalogSeedLoader::ingredientDecision))
				.pricePolicy(pricePolicy(value.child("pricePolicy"))).build();
	}


	private static SourceRow sourceRow(Cursor value) {
		value.fields("sourceRecord", "dishKey", "original", "sourceSubcategory", "decisions");
		return SourceRow.builder().sourceRecord(value.integer("sourceRecord")).dishKey(value.text("dishKey"))
				.original(value.list("original", Cursor::text)).sourceSubcategory(value.text("sourceSubcategory"))
				.decisions(value.list("decisions", CatalogSeedLoader::decision)).build();
	}


	private static Decision decision(Cursor value) {
		value.fields("field", "before", "after", "reason", "kind");
		Cursor after = value.child("after");
		AuditValue audit;
		if (after.node().isNull()) {
			audit = new NullValue();
		} else if (after.node().isString()) {
			audit = new TextValue(after.text());
		} else if (after.node().isNumber()) {
			audit = new NumberValue(after.decimal());
		} else if (after.node().isArray()) {
			audit = new RecipeValue(after.list(CatalogSeedLoader::line));
		} else {
			throw after.invalid("expected text, number, recipe array or null");
		}
		return Decision.builder().field(value.text("field")).before(value.text("before")).after(audit)
				.reason(value.text("reason")).kind(value.text("kind")).build();
	}


	private static IngredientDecision ingredientDecision(Cursor value) {
		value.fields("ingredientKey", "aliases", "standardUnit", "sampleUnitPrice", "commodityGroup", "rationale");
		return IngredientDecision.builder().ingredientKey(value.text("ingredientKey"))
				.aliases(value.list("aliases", Cursor::text)).standardUnit(value.text("standardUnit"))
				.sampleUnitPrice(value.decimal("sampleUnitPrice")).commodityGroup(value.text("commodityGroup"))
				.rationale(value.text("rationale")).build();
	}


	private static PricePolicy pricePolicy(Cursor value) {
		value.fields("disclaimer", "targetFoodCost", "roundingIncrement", "algorithm", "waterPolicy",
				"originalPriceReviews", "missingSourcePrices", "dishPrices");
		Cursor prices = value.child("dishPrices");
		if (!prices.node().isObject()) {
			throw prices.invalid("expected object");
		}
		var mapped = new LinkedHashMap<String, DishPrice>();
		prices.node().properties().forEach(entry -> {
			Cursor price = prices.child(entry.getKey());
			price.fields("recipeCost", "disposition", "standardPrice", "reason");
			mapped.put(entry.getKey(),
					DishPrice.builder().recipeCost(price.decimal("recipeCost")).disposition(price.text("disposition"))
							.standardPrice(price.decimal("standardPrice")).reason(price.text("reason")).build());
		});
		return PricePolicy.builder().disclaimer(value.text("disclaimer")).targetFoodCost(value.text("targetFoodCost"))
				.roundingIncrement(value.decimal("roundingIncrement")).algorithm(value.text("algorithm"))
				.waterPolicy(value.text("waterPolicy")).originalPriceReviews(value.integer("originalPriceReviews"))
				.missingSourcePrices(value.integer("missingSourcePrices")).dishPrices(mapped).build();
	}

	record Cursor(String resource, String path, JsonNode node) {
		void fields(String... names) {
			if (node == null || !node.isObject()) {
				throw invalid("expected object");
			}
			Set<String> expected = Set.of(names);
			List<String> issues = new ArrayList<>();
			node.properties().forEach(entry -> {
				if (!expected.contains(entry.getKey())) {
					issues.add(child(entry.getKey()).issue("unexpected field"));
				}
			});
			for (String name : names) {
				if (!node.has(name)) {
					issues.add(child(name).issue("missing field"));
				}
			}
			if (!issues.isEmpty()) {
				throw new InvalidCatalogSeedException(issues);
			}
		}


		Cursor child(String name) {
			return new Cursor(resource, path + "." + safe(name), node.get(name));
		}


		String text(String name) {
			return child(name).text();
		}


		String text() {
			if (node == null || !node.isString()) {
				throw invalid("expected text");
			}
			return node.asString();
		}


		String nullableText(String name) {
			Cursor value = child(name);
			return value.node().isNull() ? null : value.text();
		}


		int integer(String name) {
			Cursor value = child(name);
			if (!value.node().isIntegralNumber()) {
				throw value.invalid("expected integer");
			}
			try {
				return value.decimal().intValueExact();
			} catch (ArithmeticException exception) {
				throw new InvalidCatalogSeedException(List.of(value.issue("integer out of range")), exception);
			}
		}


		boolean bool(String name) {
			Cursor value = child(name);
			if (!value.node().isBoolean()) {
				throw value.invalid("expected boolean");
			}
			return value.node().asBoolean();
		}


		BigDecimal decimal(String name) {
			return child(name).decimal();
		}


		BigDecimal decimal() {
			if (node == null || !node.isNumber()) {
				throw invalid("expected JSON number");
			}
			return node.decimalValue();
		}


		<T> List<T> list(String name, Function<Cursor, T> parser) {
			return child(name).list(parser);
		}


		<T> List<T> list(Function<Cursor, T> parser) {
			if (node == null || !node.isArray()) {
				throw invalid("expected array");
			}
			List<T> result = new ArrayList<>();
			for (int index = 0; index < node.size(); index++) {
				result.add(parser.apply(new Cursor(resource, path + "[" + index + "]", node.get(index))));
			}
			return List.copyOf(result);
		}


		InvalidCatalogSeedException invalid(String detail) {
			return new InvalidCatalogSeedException(List.of(issue(detail)));
		}


		String issue(String detail) {
			return resource + " [" + path + "] field: " + detail;
		}
	}

	static String safe(String value) {
		if (value == null || !value.matches("[A-Za-z0-9_.\\[\\]-]{1,100}")) {
			return "<invalid-key>";
		}
		return value;
	}
}
