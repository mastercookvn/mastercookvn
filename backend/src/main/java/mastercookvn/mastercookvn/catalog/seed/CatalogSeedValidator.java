package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import mastercookvn.mastercookvn.catalog.DishImages;
import mastercookvn.mastercookvn.catalog.InvalidDishImageException;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.*;

public final class CatalogSeedValidator {
	private static final List<String> CATEGORY_KEYS = List.of("cold-appetizer", "hot-appetizer", "main-course",
			"dessert", "beverage");

	private static final List<String> CATEGORY_NAMES = List.of("Khai vị lạnh", "Khai vị nóng", "Món chính",
			"Tráng miệng", "Đồ uống");

	private static final List<String> SOURCE_CATEGORIES = List.of("Cold Appetizer", "Hot Appetizer", "Main Course",
			"Desserts", "Beverages");

	private static final List<String> SOURCE_HEADERS = List.of("ID", "Name", "Category", "Subcategories", "Price",
			"Image LINK(s)*", "Source/Origin", "Nguyên liệu", "", "", "Quy ước dữ liệu", "");

	private static final Set<String> UNITS = Set.of("g", "ml", "piece");

	private static final Set<String> KINDS = Set.of("NORMALIZATION", "ASSUMPTION", "MERGE", "PRICE_REVIEW",
			"IMAGE_REPAIR");

	public ValidatedCatalogSeed validate(CatalogSeedDataset dataset) {
		return ValidatedCatalogSeed.from(dataset);
	}


	static void check(CatalogSeedDataset dataset) {
		if (dataset == null) {
			throw new InvalidCatalogSeedException(List.of("manifest.json [$] dataset: required"));
		}
		var checks = new Checks();
		checks.manifest(dataset);
		checks.catalog(dataset.catalog());
		checks.provenance(dataset);
		if (!checks.issues.isEmpty()) {
			throw new InvalidCatalogSeedException(checks.issues);
		}
	}


	static boolean validNumber(BigDecimal number, int scale) {
		if (number == null || number.signum() <= 0) {
			return false;
		}
		BigDecimal significant = number.stripTrailingZeros();
		return significant.scale() <= scale && (long) significant.precision() - significant.scale() <= 24 - scale;
	}


	private static String canonical(String name) {
		if (name == null) {
			return "";
		}
		return Normalizer.normalize(name, Normalizer.Form.NFC).replaceAll("(?U)[\\s\\p{javaWhitespace}]+", " ").strip()
				.toLowerCase(Locale.ROOT);
	}


	private static boolean blank(String text) {
		return canonical(text).isEmpty();
	}


	private static boolean same(BigDecimal first, BigDecimal second) {
		return first != null && second != null && first.compareTo(second) == 0;
	}

	private static final class Checks {
		private final List<String> issues = new ArrayList<>();

		private final Map<String, Category> categories = new LinkedHashMap<>();

		private final Map<String, Ingredient> ingredients = new LinkedHashMap<>();

		private final Map<String, Dish> dishes = new LinkedHashMap<>();

		private record Location(String resource, String key) {
		}

		private static final Location MANIFEST = new Location("manifest.json", "$");

		private void require(boolean condition, Location location, String field, String detail) {
			if (!condition) {
				issues.add(location.resource() + " [" + CatalogSeedLoader.safe(location.key()) + "] " + field + ": "
						+ detail);
			}
		}


		private void catalogIssue(boolean condition, String key, String field, String detail) {
			require(condition, new Location("catalog.json", key), field, detail);
		}


		private void audit(boolean condition, String key, String field, String detail) {
			require(condition, new Location("provenance.json", key), field, detail);
		}


		private void manifest(CatalogSeedDataset dataset) {
			Manifest manifest = dataset.manifest();
			require("catalog".equals(manifest.family()), MANIFEST, "family", "expected catalog");
			require("catalog-v1".equals(manifest.version()), MANIFEST, "version", "expected catalog-v1");
			require(manifest.sourceRowCount() == 200, MANIFEST, "sourceRowCount", "expected 200");
			require(manifest.sourceSha256() != null && manifest.sourceSha256().matches("[0-9a-f]{64}"), MANIFEST,
					"sourceSha256", "expected SHA-256");
			require(hashMatches(manifest.catalogSha256(), dataset.hashes().catalogSha256()), MANIFEST, "catalogSha256",
					"raw-byte sha256 mismatch");
			require(hashMatches(manifest.provenanceSha256(), dataset.hashes().provenanceSha256()), MANIFEST,
					"provenanceSha256", "raw-byte sha256 mismatch");
			require(CatalogSeedLoader.checksum(dataset.hashes().catalogSha256(), dataset.hashes().provenanceSha256())
					.equals(manifest.datasetChecksum()), MANIFEST, "datasetChecksum", "checksum mismatch");
			Counts counts = manifest.counts();
			if (counts == null) {
				require(false, MANIFEST, "counts", "required");
				return;
			}
			Catalog catalog = dataset.catalog();
			require(counts.categories() == catalog.categories().size(), MANIFEST, "counts.categories",
					"count mismatch");
			require(counts.ingredients() == catalog.ingredients().size() && counts.ingredients() > 0, MANIFEST,
					"counts.ingredients", "count mismatch or empty");
			require(counts.dishes() == catalog.dishes().size() && counts.dishes() > 0, MANIFEST, "counts.dishes",
					"count mismatch or empty");
			require(counts.recipeLines() == catalog.dishes().stream().mapToInt(dish -> dish.recipe().size()).sum(),
					MANIFEST, "counts.recipeLines", "count mismatch");
		}


		private boolean hashMatches(String expected, String actual) {
			return expected != null && expected.matches("[0-9a-f]{64}") && expected.equals(actual);
		}


		private void identity(String key, String name, Set<String> keys, Set<String> names) {
			catalogIssue(key != null && key.matches("[a-z]+(?:-[a-z0-9]+)*"), key, "key", "invalid stable key");
			catalogIssue(keys.add(key), key, "key", "duplicate stable key");
			catalogIssue(!blank(name), key, "name", "required nonblank name");
			catalogIssue(names.add(canonical(name)), key, "name", "duplicate canonical name");
		}


		private void catalog(Catalog catalog) {
			Set<String> keys = new HashSet<>();
			Set<String> names = new HashSet<>();
			catalogIssue(catalog.categories().size() == 5, "$", "categories", "expected five categories");
			int index = 0;
			for (Category category : catalog.categories()) {
				identity(category.key(), category.name(), keys, names);
				categories.put(category.key(), category);
				catalogIssue(category.active(), category.key(), "active", "must be active");
				catalogIssue(index < 5 && CATEGORY_KEYS.get(index).equals(category.key()), category.key(), "key",
						"unexpected category order or key");
				catalogIssue(index < 5 && CATEGORY_NAMES.get(index).equals(category.name()), category.key(), "name",
						"unexpected category name");
				catalogIssue(category.sortOrder() == ++index, category.key(), "sortOrder", "unexpected category order");
			}
			keys.clear();
			names.clear();
			for (Ingredient ingredient : catalog.ingredients()) {
				identity(ingredient.key(), ingredient.name(), keys, names);
				ingredients.put(ingredient.key(), ingredient);
				catalogIssue(ingredient.active(), ingredient.key(), "active", "must be active");
				catalogIssue(ingredient.standardUnit() != null && UNITS.contains(ingredient.standardUnit()),
						ingredient.key(), "standardUnit", "expected g, ml or piece");
				catalogIssue(validNumber(ingredient.currentPrice(), 0), ingredient.key(), "currentPrice",
						"expected positive whole VND numeric(24,0)");
			}
			keys.clear();
			names.clear();
			for (Dish dish : catalog.dishes()) {
				identity(dish.key(), dish.name(), keys, names);
				dishes.put(dish.key(), dish);
				catalogIssue(categories.containsKey(dish.categoryKey()), dish.key(), "categoryKey", "unknown category");
				catalogIssue(dish.available(), dish.key(), "available", "must be available");
				catalogIssue(validNumber(dish.standardPrice(), 0), dish.key(), "standardPrice",
						"expected positive whole VND numeric(24,0)");
				try {
					catalogIssue(
							Objects.equals(DishImages.normalizeExternalUrl(dish.externalImageUrl()),
									dish.externalImageUrl()),
							dish.key(), "externalImageUrl", "must already be curated");
				} catch (InvalidDishImageException exception) {
					catalogIssue(false, dish.key(), "externalImageUrl", "invalid HTTP(S) image URL");
				}
				catalogIssue(!dish.recipe().isEmpty(), dish.key(), "recipe", "must not be empty");
				Set<String> recipeIngredients = new HashSet<>();
				for (RecipeLine line : dish.recipe()) {
					catalogIssue(ingredients.containsKey(line.ingredientKey()), dish.key(), "recipe.ingredientKey",
							"unknown ingredient");
					catalogIssue(recipeIngredients.add(line.ingredientKey()), dish.key(), "recipe.ingredientKey",
							"duplicate ingredient");
					catalogIssue(validNumber(line.standardQuantity(), 6), dish.key(), "recipe.standardQuantity",
							"expected positive numeric(24,6)");
				}
			}
		}


		private void provenance(CatalogSeedDataset dataset) {
			Provenance provenance = dataset.provenance();
			audit("dish.csv".equals(provenance.sourceFile()), "$", "sourceFile", "unexpected source identity");
			audit(Objects.equals(dataset.manifest().sourceSha256(), provenance.sourceSha256()), "$", "sourceSha256",
					"manifest/source hash mismatch");
			audit(provenance.sourceRowCount() == 200, "$", "sourceRowCount", "expected 200");
			audit(SOURCE_HEADERS.equals(provenance.sourceHeaders()), "$", "sourceHeaders",
					"unexpected ordered headers");
			audit(provenance.rows().size() == 200, "$", "rows", "expected all 200 source records");
			Set<Integer> records = new HashSet<>();
			Set<String> mapped = new HashSet<>();
			Map<String, Integer> groups = new HashMap<>();
			provenance.rows().forEach(row -> groups.merge(row.dishKey(), 1, Integer::sum));
			int reviews = 0;
			for (SourceRow row : provenance.rows()) {
				String key = "sourceRecord-" + row.sourceRecord();
				audit(row.sourceRecord() >= 1 && row.sourceRecord() <= 200 && records.add(row.sourceRecord()), key,
						"sourceRecord", "duplicate or out-of-range source record");
				Dish dish = dishes.get(row.dishKey());
				audit(dish != null, key, "dishKey", "unknown dish mapping");
				mapped.add(row.dishKey());
				audit(row.original().size() == SOURCE_HEADERS.size(), key, "original", "expected twelve ordered cells");
				if (row.original().size() != SOURCE_HEADERS.size() || dish == null) {
					continue;
				}
				audit(Objects.equals(row.sourceSubcategory(), row.original().get(3)), key, "sourceSubcategory",
						"original cell mismatch");
				int categoryIndex = SOURCE_CATEGORIES.indexOf(row.original().get(2));
				audit(categoryIndex >= 0 && CATEGORY_KEYS.get(categoryIndex).equals(dish.categoryKey()), key, "dishKey",
						"source category and target category disagree");
				boolean priced = !blank(row.original().get(4));
				reviews += priced ? 1 : 0;
				decisions(row, dish, priced, groups.get(row.dishKey()) > 1);
			}
			audit(records.size() == 200, "$", "sourceRecord", "incomplete source coverage");
			audit(mapped.equals(dishes.keySet()), "$", "dishKey", "incomplete dish mapping coverage");
			ingredientDecisions(provenance.ingredientDecisions());
			pricePolicy(provenance, reviews, 200 - reviews);
		}


		private void decisions(SourceRow row, Dish dish, boolean priced, boolean merged) {
			String key = "sourceRecord-" + row.sourceRecord();
			Map<String, Decision> byField = new HashMap<>();
			boolean merge = false;
			int priceReviews = 0;
			for (Decision decision : row.decisions()) {
				validateDecision(row, dish, decision, priced);
				audit(byField.put(decision.field(), decision) == null, key, "decisions.field",
						"duplicate field decision");
				if ("dishKey".equals(decision.field())) {
					merge = "MERGE".equals(decision.kind());
				}
				if ("PRICE_REVIEW".equals(decision.kind())) {
					priceReviews++;
					audit("standardPrice".equals(decision.field()), key, "decisions.field",
							"price review must review price");
				}
			}
			audit(byField.containsKey("recipe") && byField.containsKey("standardPrice"), key, "decisions",
					"missing recipe or price review");
			audit(priceReviews == (priced ? 1 : 0), key, "decisions", "incomplete original-price review");
			audit(!merged || merge, key, "decisions", "unexplained merged mapping");
			unexplainedChanges(row, dish, byField.keySet());
		}


		private void unexplainedChanges(SourceRow row, Dish dish, Set<String> fields) {
			String key = "sourceRecord-" + row.sourceRecord();
			audit(Objects.equals(row.original().get(1), dish.name()) || fields.contains("name"), key, "decisions.name",
					"unexplained name change");
			String originalImage = row.original().get(5);
			audit(Objects.equals(blank(originalImage) ? null : originalImage, dish.externalImageUrl())
					|| fields.contains("externalImageUrl"), key, "decisions.externalImageUrl",
					"unexplained image change");
		}


		private void validateDecision(SourceRow row, Dish dish, Decision decision, boolean priced) {
			String key = "sourceRecord-" + row.sourceRecord();
			audit(!blank(decision.reason()), key, "decisions.reason", "required");
			audit(decision.kind() != null && KINDS.contains(decision.kind()), key, "decisions.kind",
					"unsupported decision kind");
			String original = switch (decision.field()) {
				case "recipe" -> row.original().get(7);
				case "standardPrice" -> row.original().get(4);
				case "name" -> row.original().get(1);
				case "externalImageUrl" -> row.original().get(5);
				case "dishKey" -> "sourceRecord:" + row.sourceRecord();
				case null, default -> null;
			};
			audit(original != null, key, "decisions.field", "unsupported audited field");
			audit(Objects.equals(original, decision.before()), key, "decisions.before", "original value mismatch");
			audit(matchesAfter(decision, dish), key, "decisions.after", "target value mismatch");
			if ("standardPrice".equals(decision.field())) {
				audit((priced ? "PRICE_REVIEW" : "ASSUMPTION").equals(decision.kind()), key, "decisions.kind",
						"price review disposition mismatch");
			}
		}


		private boolean matchesAfter(Decision decision, Dish dish) {
			return switch (decision.after()) {
				case RecipeValue recipe ->
					"recipe".equals(decision.field()) && sameRecipe(recipe.value(), dish.recipe());
				case NumberValue number ->
					"standardPrice".equals(decision.field()) && same(number.value(), dish.standardPrice());
				case TextValue text ->
					text.value() != null && Objects.equals(text.value(), targetText(decision.field(), dish));
				case NullValue ignored ->
					"externalImageUrl".equals(decision.field()) && dish.externalImageUrl() == null;
				case null -> false;
			};
		}


		private String targetText(String field, Dish dish) {
			return switch (field) {
				case "name" -> dish.name();
				case "externalImageUrl" -> dish.externalImageUrl();
				case "dishKey" -> dish.key();
				case null, default -> null;
			};
		}


		private boolean sameRecipe(List<RecipeLine> first, List<RecipeLine> second) {
			if (first.size() != second.size()) {
				return false;
			}
			for (int index = 0; index < first.size(); index++) {
				if (!Objects.equals(first.get(index).ingredientKey(), second.get(index).ingredientKey())
						|| !same(first.get(index).standardQuantity(), second.get(index).standardQuantity())) {
					return false;
				}
			}
			return true;
		}


		private void ingredientDecisions(List<IngredientDecision> decisions) {
			Set<String> covered = new HashSet<>();
			Map<String, String> aliases = new HashMap<>();
			for (IngredientDecision decision : decisions) {
				String key = decision.ingredientKey();
				Ingredient ingredient = ingredients.get(key);
				audit(covered.add(key), key, "ingredientDecisions.ingredientKey", "duplicate ingredient review");
				audit(ingredient != null, key, "ingredientDecisions.ingredientKey", "unknown ingredient");
				audit(!decision.aliases().isEmpty(), key, "aliases", "missing aliases");
				audit(!blank(decision.commodityGroup()), key, "commodityGroup", "required");
				audit(!blank(decision.rationale()), key, "rationale", "required");
				if (ingredient != null) {
					audit(Objects.equals(ingredient.standardUnit(), decision.standardUnit()), key, "standardUnit",
							"catalog unit mismatch");
					audit(same(ingredient.currentPrice(), decision.sampleUnitPrice()), key, "sampleUnitPrice",
							"catalog price mismatch");
				}
				for (String alias : decision.aliases()) {
					audit(!blank(alias), key, "aliases", "blank alias");
					String previous = aliases.putIfAbsent(canonical(alias), key);
					audit(previous == null || previous.equals(key), key, "aliases", "alias has multiple targets");
				}
			}
			audit(covered.equals(ingredients.keySet()), "$", "ingredientDecisions", "incomplete ingredient reviews");
		}


		private void pricePolicy(Provenance provenance, int reviews, int missing) {
			PricePolicy policy = provenance.pricePolicy();
			if (policy == null) {
				audit(false, "$", "pricePolicy", "required");
				return;
			}
			audit(!blank(policy.disclaimer()), "$", "pricePolicy.disclaimer", "required");
			audit(!blank(policy.algorithm()), "$", "pricePolicy.algorithm", "required");
			audit(!blank(policy.waterPolicy()), "$", "pricePolicy.waterPolicy", "required");
			audit("0.35".equals(policy.targetFoodCost()), "$", "pricePolicy.targetFoodCost",
					"unexpected frozen reference");
			audit(same(new BigDecimal("1000"), policy.roundingIncrement()), "$", "pricePolicy.roundingIncrement",
					"unexpected frozen reference");
			audit(policy.originalPriceReviews() == reviews, "$", "pricePolicy.originalPriceReviews",
					"review count mismatch");
			audit(policy.missingSourcePrices() == missing, "$", "pricePolicy.missingSourcePrices",
					"source count mismatch");
			audit(policy.dishPrices().keySet().equals(dishes.keySet()), "$", "pricePolicy.dishPrices",
					"incomplete price coverage");
			for (var entry : policy.dishPrices().entrySet()) {
				String key = entry.getKey();
				Dish dish = dishes.get(key);
				DishPrice price = entry.getValue();
				audit(price != null, key, "dishPrices", "required");
				if (dish == null || price == null) {
					continue;
				}
				audit("FORMULA".equals(price.disposition()) || "RETAINED".equals(price.disposition()), key,
						"dishPrices.disposition", "unsupported disposition");
				if ("RETAINED".equals(price.disposition())) {
					boolean originalRetained = provenance.rows().stream()
							.filter(row -> key.equals(row.dishKey()) && row.original().size() == SOURCE_HEADERS.size())
							.anyMatch(row -> retainedPrice(row.original().get(4), price.standardPrice()));
					audit(originalRetained, key, "dishPrices.disposition",
							"retained price must match a reviewed original price");
				}
				audit(!blank(price.reason()), key, "dishPrices.reason", "required");
				audit(same(dish.standardPrice(), price.standardPrice()), key, "dishPrices.standardPrice",
						"catalog price mismatch");
				audit(same(recipeCost(dish), price.recipeCost()), key, "dishPrices.recipeCost",
						"catalog recipe cost mismatch");
			}
		}


		private BigDecimal recipeCost(Dish dish) {
			BigDecimal cost = BigDecimal.ZERO;
			for (RecipeLine line : dish.recipe()) {
				Ingredient ingredient = ingredients.get(line.ingredientKey());
				if (ingredient == null || ingredient.currentPrice() == null || line.standardQuantity() == null) {
					return null;
				}
				cost = cost.add(ingredient.currentPrice().multiply(line.standardQuantity()));
			}
			return cost;
		}


		private boolean retainedPrice(String original, BigDecimal price) {
			if (original == null || !original.matches("[0-9]{1,3}(?:,[0-9]{3})* ₫") || price == null) {
				return false;
			}
			return same(new BigDecimal(original.replace(",", "").replace(" ₫", "")), price);
		}
	}
}
