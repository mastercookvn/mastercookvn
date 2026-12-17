package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.Builder;

@Builder(toBuilder = true)
public record CatalogSeedDataset(Manifest manifest, Catalog catalog, Provenance provenance, HashEvidence hashes) {
	public CatalogSeedDataset {
		Objects.requireNonNull(manifest);
		Objects.requireNonNull(catalog);
		Objects.requireNonNull(provenance);
		Objects.requireNonNull(hashes);
	}

	@Builder(toBuilder = true)
	public record Manifest(String family, String version, String sourceSha256, int sourceRowCount, String catalogSha256,
			String provenanceSha256, String datasetChecksum, Counts counts) {
	}

	@Builder(toBuilder = true)
	public record Counts(int categories, int ingredients, int dishes, int recipeLines) {
	}

	public record HashEvidence(String catalogSha256, String provenanceSha256) {
	}

	public record Catalog(List<Category> categories, List<Ingredient> ingredients, List<Dish> dishes) {
		@Builder(toBuilder = true)
		public Catalog {
			categories = List.copyOf(categories);
			ingredients = List.copyOf(ingredients);
			dishes = List.copyOf(dishes);
		}
	}

	@Builder(toBuilder = true)
	public record Category(String key, String name, int sortOrder, boolean active) {
	}

	@Builder(toBuilder = true)
	public record Ingredient(String key, String name, String standardUnit, BigDecimal currentPrice, boolean active) {
	}

	@Builder(toBuilder = true)
	public record Dish(String key, String categoryKey, String name, String description, String externalImageUrl,
			BigDecimal standardPrice, boolean available, List<RecipeLine> recipe) {
		public Dish {
			recipe = List.copyOf(recipe);
		}
	}

	public record RecipeLine(String ingredientKey, BigDecimal standardQuantity) {
	}

	@Builder(toBuilder = true)
	public record Provenance(String sourceFile, String sourceSha256, int sourceRowCount, List<String> sourceHeaders,
			List<SourceRow> rows, List<IngredientDecision> ingredientDecisions, PricePolicy pricePolicy) {
		public Provenance {
			sourceHeaders = List.copyOf(sourceHeaders);
			rows = List.copyOf(rows);
			ingredientDecisions = List.copyOf(ingredientDecisions);
		}
	}

	@Builder(toBuilder = true)
	public record SourceRow(int sourceRecord, String dishKey, List<String> original, String sourceSubcategory,
			List<Decision> decisions) {
		public SourceRow {
			original = List.copyOf(original);
			decisions = List.copyOf(decisions);
		}
	}

	@Builder(toBuilder = true)
	public record Decision(String field, String before, AuditValue after, String reason, String kind) {
	}

	public sealed interface AuditValue permits TextValue, NumberValue, RecipeValue, NullValue {
	}

	public record TextValue(String value) implements AuditValue {
	}

	public record NumberValue(BigDecimal value) implements AuditValue {
	}

	public record RecipeValue(List<RecipeLine> value) implements AuditValue {
		public RecipeValue {
			value = List.copyOf(value);
		}
	}

	public record NullValue() implements AuditValue {
	}

	@Builder(toBuilder = true)
	public record IngredientDecision(String ingredientKey, List<String> aliases, String standardUnit,
			BigDecimal sampleUnitPrice, String commodityGroup, String rationale) {
		public IngredientDecision {
			aliases = List.copyOf(aliases);
		}
	}

	@Builder(toBuilder = true)
	public record PricePolicy(String disclaimer, String targetFoodCost, BigDecimal roundingIncrement, String algorithm,
			String waterPolicy, int originalPriceReviews, int missingSourcePrices, Map<String, DishPrice> dishPrices) {
		public PricePolicy {
			dishPrices = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(dishPrices));
		}
	}

	@Builder(toBuilder = true)
	public record DishPrice(BigDecimal recipeCost, String disposition, BigDecimal standardPrice, String reason) {
	}
}
