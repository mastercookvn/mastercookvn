package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import mastercookvn.mastercookvn.catalog.DishImages;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;

class CatalogProvenanceTest {
	private static final String SOURCE_SHA = "ca1bcaaeb9902ec3107fa7c3a06198f54e75bc61daae4bfc43a9dc1308790116";

	private static byte[] bytes(String file) throws Exception {
		try (var stream = CatalogProvenanceTest.class.getResourceAsStream("/catalog-seed/v1/" + file)) {
			assertThat(stream).as(file).isNotNull();
			return stream.readAllBytes();
		}
	}


	private static JsonNode json(String file) throws Exception {
		return new JsonMapper().readTree(bytes(file));
	}


	private static String sha(byte[] bytes) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
	}


	@Test
	void everyOriginalRecordAndAllCellsRemainTraceable() throws Exception {
		var provenance = json("provenance.json");
		var catalog = json("catalog.json");
		assertThat(provenance.path("sourceSha256").asString()).isEqualTo(SOURCE_SHA);
		assertThat(provenance.path("sourceRowCount").asInt()).isEqualTo(200);
		assertThat(provenance.path("sourceHeaders").size()).isEqualTo(12);
		assertThat(provenance.path("sourceHeaders").get(8).asString()).isEmpty();
		assertThat(provenance.path("sourceHeaders").get(9).asString()).isEmpty();
		Set<Integer> records = new HashSet<>();
		Set<String> mapped = new HashSet<>();
		int reviews = 0;
		Map<String, Integer> categories = new HashMap<>();
		for (var row : provenance.path("rows")) {
			assertThat(records.add(row.path("sourceRecord").asInt())).isTrue();
			mapped.add(row.path("dishKey").asString());
			var cells = row.path("original");
			assertThat(cells.size()).isEqualTo(12);
			assertThat(row.path("sourceSubcategory").asString()).isEqualTo(cells.get(3).asString());
			categories.merge(cells.get(2).asString(), 1, Integer::sum);
			boolean priceReview = false;
			for (var decision : row.path("decisions")) {
				assertThat(decision.has("before")).isTrue();
				assertThat(decision.has("after")).isTrue();
				assertThat(decision.path("field").asString()).isNotBlank();
				assertThat(decision.path("reason").asString()).isNotBlank();
				assertThat(decision.path("kind").asString()).isIn("NORMALIZATION", "ASSUMPTION", "MERGE",
						"PRICE_REVIEW", "IMAGE_REPAIR");
				if ("PRICE_REVIEW".equals(decision.path("kind").asString())) {
					priceReview = true;
					assertThat(decision.path("before").asString()).isEqualTo(cells.get(4).asString());
				}
			}
			if (!cells.get(4).asString().isBlank()) {
				assertThat(priceReview).as("priced source record %s", row.path("sourceRecord")).isTrue();
				reviews++;
			}
		}
		assertThat(records)
				.containsExactlyInAnyOrderElementsOf(java.util.stream.IntStream.rangeClosed(1, 200).boxed().toList());
		assertThat(provenance.path("rows").size()).isEqualTo(200);
		assertThat(reviews).isEqualTo(52);
		assertThat(categories).containsExactlyInAnyOrderEntriesOf(
				Map.of("Cold Appetizer", 59, "Hot Appetizer", 30, "Main Course", 89, "Desserts", 21, "Beverages", 1));
		Set<String> dishes = new HashSet<>();
		for (var dish : catalog.path("dishes")) {
			dishes.add(dish.path("key").asString());
		}
		assertThat(mapped).isEqualTo(dishes);
	}


	@Test
	void orderedOriginalCellsMatchOneTimeSourceAuditWithoutReadingCsv() throws Exception {
		var provenance = json("provenance.json");
		var digest = MessageDigest.getInstance("SHA-256");
		updateCells(digest, provenance.path("sourceHeaders"));
		for (var row : provenance.path("rows")) {
			updateCells(digest, row.path("original"));
		}
		assertThat(HexFormat.of().formatHex(digest.digest()))
				.isEqualTo("67538ecebbc46ea832df65ba687c27a8b151551cb60777e216bb6381c9c13d10");
	}


	private static void updateCells(MessageDigest digest, JsonNode cells) {
		for (var cell : cells) {
			byte[] value = cell.asString().getBytes(StandardCharsets.UTF_8);
			digest.update((value.length + ":").getBytes(StandardCharsets.UTF_8));
			digest.update(value);
		}
	}


	@Test
	void everyMemberOfMergedGroupsExplainsItsMapping() throws Exception {
		Map<String, Integer> sizes = new HashMap<>();
		var rows = json("provenance.json").path("rows");
		for (var row : rows) {
			sizes.merge(row.path("dishKey").asString(), 1, Integer::sum);
		}
		for (var row : rows) {
			if (sizes.get(row.path("dishKey").asString()) > 1) {
				boolean explained = false;
				for (var decision : row.path("decisions")) {
					explained |= "MERGE".equals(decision.path("kind").asString())
							&& "dishKey".equals(decision.path("field").asString());
				}
				assertThat(explained).as("merge source record %s", row.path("sourceRecord")).isTrue();
			}
		}
	}


	@Test
	void riceAliasesAreNotSummedAndNamedRecipeContradictionsAreRepaired() throws Exception {
		Map<String, Map<String, BigDecimal>> recipes = new HashMap<>();
		for (var dish : json("catalog.json").path("dishes")) {
			Map<String, BigDecimal> recipe = new HashMap<>();
			for (var line : dish.path("recipe")) {
				recipe.put(line.path("ingredientKey").asString(),
						new BigDecimal(line.path("standardQuantity").asString()));
			}
			recipes.put(dish.path("key").asString(), recipe);
		}
		for (String key : new String[]{"am-phu-rice", "crispy-rice-kho-quet"}) {
			assertThat(recipes.get(key).get("white-rice")).isEqualByComparingTo("1200");
		}
		assertThat(recipes.get("shrimp-pork-coconut-salad")).containsKeys("shrimp", "pork-shoulder");
		assertThat(recipes.get("fruit-shaped-mung-cake")).containsKey("mung-bean").doesNotContainKeys("watermelon",
				"pineapple", "dragon-fruit", "grape");
		assertThat(recipes.get("vanilla-ice-cream")).containsKey("vanilla").doesNotContainKey("cocoa");
		assertThat(recipes.get("chocolate-ice-cream")).containsKey("cocoa").doesNotContainKey("vanilla");
		assertThat(recipes.get("ginger-lemongrass-lobster")).containsKey("lobster").doesNotContainKey("shrimp");
	}


	@Test
	void spellingCorrectionsExplainBeforeAfterAndReason() throws Exception {
		var rows = json("provenance.json").path("rows");
		for (var correction : Map.of("Kem vali", "Kem vani", "Chè hặp cẳm", "Chè thập cẩm").entrySet()) {
			boolean found = false;
			for (var row : rows) {
				for (var decision : row.path("decisions")) {
					if (correction.getKey().equals(decision.path("before").asString())
							&& correction.getValue().equals(decision.path("after").asString())) {
						assertThat(decision.path("reason").asString()).isNotBlank();
						found = true;
					}
				}
			}
			assertThat(found).as(correction.getKey()).isTrue();
		}
	}


	@Test
	void catalogHasConsistentUnitsUniqueReferencesAndUsableExactPrices() throws Exception {
		var catalog = json("catalog.json");
		Set<String> categories = new HashSet<>();
		int order = 1;
		for (var category : catalog.path("categories")) {
			assertThat(categories.add(category.path("key").asString())).isTrue();
			assertThat(category.path("sortOrder").asInt()).isEqualTo(order++);
			assertThat(category.path("active").asBoolean()).isTrue();
		}
		assertThat(categories).hasSize(5);
		Map<String, BigDecimal> prices = new HashMap<>();
		Map<String, String> units = new HashMap<>();
		Set<String> ingredientNames = new HashSet<>();
		for (var ingredient : catalog.path("ingredients")) {
			String key = ingredient.path("key").asString();
			assertThat(key).matches("[a-z]+(?:-[a-z0-9]+)*");
			assertThat(prices.put(key, new BigDecimal(ingredient.path("currentPrice").asString()))).isNull();
			assertThat(ingredientNames.add(ingredient.path("name").asString())).isTrue();
			assertThat(ingredient.path("standardUnit").asString()).isIn("g", "ml", "piece");
			units.put(key, ingredient.path("standardUnit").asString());
			assertThat(prices.get(key)).isPositive();
			assertThat(prices.get(key).stripTrailingZeros().scale()).isLessThanOrEqualTo(0);
		}
		Set<String> dishKeys = new HashSet<>();
		var provenance = json("provenance.json");
		Set<String> usedIngredients = new HashSet<>();
		for (var dish : catalog.path("dishes")) {
			assertThat(dishKeys.add(dish.path("key").asString())).isTrue();
			assertThat(dish.path("key").asString()).matches("[a-z]+(?:-[a-z0-9]+)*");
			assertThat(categories).contains(dish.path("categoryKey").asString());
			assertThat(Normalizer.isNormalized(dish.path("name").asString(), Normalizer.Form.NFC)).isTrue();
			if (!dish.path("externalImageUrl").isNull()) {
				String url = dish.path("externalImageUrl").asString();
				assertThat(DishImages.normalizeExternalUrl(url)).isEqualTo(url);
			}
			Set<String> recipeIngredients = new HashSet<>();
			BigDecimal cost = BigDecimal.ZERO;
			for (var line : dish.path("recipe")) {
				String key = line.path("ingredientKey").asString();
				assertThat(recipeIngredients.add(key)).isTrue();
				assertThat(prices).containsKey(key);
				usedIngredients.add(key);
				BigDecimal quantity = new BigDecimal(line.path("standardQuantity").asString());
				assertThat(quantity).isPositive();
				assertThat(quantity.stripTrailingZeros().scale()).isLessThanOrEqualTo(6);
				if ("piece".equals(units.get(key))) {
					assertThat(quantity.stripTrailingZeros().scale()).isLessThanOrEqualTo(0);
				}
				cost = cost.add(quantity.multiply(prices.get(key)));
			}
			assertThat(recipeIngredients).isNotEmpty();
			BigDecimal price = new BigDecimal(dish.path("standardPrice").asString());
			assertThat(price).isPositive();
			assertThat(price.stripTrailingZeros().scale()).isLessThanOrEqualTo(0);
			assertThat(price.remainder(new BigDecimal("1000"))).as(dish.path("key").asString()).isZero();
			var policy = provenance.path("pricePolicy").path("dishPrices").path(dish.path("key").asString());
			assertThat(new BigDecimal(policy.path("recipeCost").asString())).isEqualByComparingTo(cost);
			assertThat(new BigDecimal(policy.path("standardPrice").asString())).isEqualByComparingTo(price);
			if ("FORMULA".equals(policy.path("disposition").asString())) {
				assertThat(price).isEqualByComparingTo(CatalogCuration.samplePrice(dish.path("key").asString(), cost));
			} else {
				assertThat(policy.path("reason").asString()).isNotBlank();
			}
		}
		Set<String> decisions = new HashSet<>();
		for (var decision : provenance.path("ingredientDecisions")) {
			String key = decision.path("ingredientKey").asString();
			assertThat(decisions.add(key)).isTrue();
			assertThat(decision.path("aliases").size()).isPositive();
			assertThat(decision.path("rationale").asString()).isNotBlank();
			assertThat(decision.path("standardUnit").asString()).isEqualTo(units.get(key));
			assertThat(new BigDecimal(decision.path("sampleUnitPrice").asString()))
					.isEqualByComparingTo(prices.get(key));
		}
		assertThat(decisions).isEqualTo(prices.keySet());
		assertThat(usedIngredients).isEqualTo(prices.keySet());
	}


	@Test
	void roundedDishPricesRemainConsistentAcrossSourceDecisions() throws Exception {
		Map<String, BigDecimal> prices = new HashMap<>();
		for (var dish : json("catalog.json").path("dishes")) {
			prices.put(dish.path("key").asString(), new BigDecimal(dish.path("standardPrice").asString()));
		}
		assertThat(prices.get("mixed-salad")).isEqualByComparingTo("162000");
		for (var row : json("provenance.json").path("rows")) {
			for (var decision : row.path("decisions")) {
				if ("standardPrice".equals(decision.path("field").asString())) {
					assertThat(new BigDecimal(decision.path("after").asString()))
							.as("source record %s", row.path("sourceRecord"))
							.isEqualByComparingTo(prices.get(row.path("dishKey").asString()));
				}
			}
		}
	}


	@Test
	void manifestHashesFinalRawBytesAndActualCounts() throws Exception {
		var manifest = json("manifest.json");
		var catalog = json("catalog.json");
		String catalogSha = sha(bytes("catalog.json"));
		String provenanceSha = sha(bytes("provenance.json"));
		assertThat(manifest.path("family").asString()).isEqualTo("catalog");
		assertThat(manifest.path("version").asString()).isEqualTo("catalog-v1");
		assertThat(manifest.path("sourceSha256").asString()).isEqualTo(SOURCE_SHA);
		assertThat(manifest.path("sourceRowCount").asInt()).isEqualTo(200);
		assertThat(manifest.path("catalogSha256").asString()).isEqualTo(catalogSha);
		assertThat(manifest.path("provenanceSha256").asString()).isEqualTo(provenanceSha);
		assertThat(manifest.path("datasetChecksum").asString()).isEqualTo(
				sha(("catalog-v1\n" + catalogSha + "\n" + provenanceSha + "\n").getBytes(StandardCharsets.UTF_8)));
		int lines = 0;
		for (var dish : catalog.path("dishes")) {
			lines += dish.path("recipe").size();
		}
		for (String field : new String[]{"categories", "ingredients", "dishes"}) {
			assertThat(manifest.path("counts").path(field).asInt()).isEqualTo(catalog.path(field).size());
		}
		assertThat(manifest.path("counts").path("recipeLines").asInt()).isEqualTo(lines);
	}
}
