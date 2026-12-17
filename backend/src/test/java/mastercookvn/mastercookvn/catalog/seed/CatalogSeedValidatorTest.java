package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedLoaderTest.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogSeedValidatorTest {
	@Test
	void validatesPureDatasetAndExposesImmutableSnapshots() throws Exception {
		var dataset = loader(resources()).readDataset();
		var categories = new ArrayList<>(dataset.catalog().categories());
		var copied = dataset.toBuilder().catalog(dataset.catalog().toBuilder().categories(categories).build()).build();
		categories.clear();
		var validated = new CatalogSeedValidator().validate(copied);
		assertThat(validated.categories()).hasSize(5);
		assertThatThrownBy(() -> validated.categories().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> validated.ingredients().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> validated.dishes().getFirst().recipe().clear())
				.isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> dataset.provenance().rows().getFirst().original().clear())
				.isInstanceOf(UnsupportedOperationException.class);
		assertThat(java.util.Arrays.stream(ValidatedCatalogSeed.class.getDeclaredConstructors())
				.noneMatch(c -> java.lang.reflect.Modifier.isPublic(c.getModifiers()))).isTrue();
	}


	@Test
	void rejectsIdentityCountStatusUnitNameAndReferenceErrors() throws Exception {
		for (String field : List.of("family", "version", "sourceSha256", "sourceRowCount")) {
			assertInvalid(
					changed("manifest.json", root -> root.put(field, field.equals("sourceRowCount") ? 199 : "bad")),
					field);
		}
		for (String type : List.of("categories", "ingredients", "dishes")) {
			assertInvalid(
					changed("catalog.json", root -> rows(root, type).get(1).put("key", first(root, type).get("key"))),
					"key");
			assertInvalid(
					changed("catalog.json", root -> rows(root, type).get(1).put("name", first(root, type).get("name"))),
					"name");
			assertInvalid(changed("catalog.json", root -> first(root, type).put("name", " \u00a0 ")), "name");
			assertInvalid(
					changed("catalog.json",
							root -> first(root, type).put(type.equals("dishes") ? "available" : "active", false)),
					type.equals("dishes") ? "available" : "active");
		}
		assertInvalid(changed("catalog.json", root -> first(root, "categories").put("sortOrder", 2)), "sortOrder");
		assertInvalid(changed("catalog.json", root -> first(root, "ingredients").put("standardUnit", "kg")),
				"standardUnit");
		assertInvalid(changed("catalog.json", root -> first(root, "dishes").put("categoryKey", "missing")),
				"categoryKey");
		assertInvalid(
				changed("catalog.json", root -> first(first(root, "dishes"), "recipe").put("ingredientKey", "missing")),
				"ingredientKey");
		assertInvalid(changed("catalog.json", root -> first(root, "dishes").put("recipe", List.of())), "recipe");
		assertInvalid(
				changed("catalog.json",
						root -> rows(first(root, "dishes"), "recipe").add(first(first(root, "dishes"), "recipe"))),
				"ingredientKey");
		assertInvalid(changed("catalog.json", root -> first(root, "dishes").put("externalImageUrl", "file:///private")),
				"externalImageUrl");
		assertInvalid(changed("manifest.json", root -> objectCounts(root).put("recipeLines", 0)), "recipeLines");
	}


	@Test
	void canonicalNamesCollapseUnicodeWhitespaceAndCaseButPreserveAccents() throws Exception {
		assertInvalid(changed("catalog.json", root -> {
			first(root, "ingredients").put("name", "Bò Xanh");
			rows(root, "ingredients").get(1).put("name", "  BO\u0300\u00a0 \u001c\tXANH ");
		}), "name");
		var data = changed("catalog.json", root -> {
			first(root, "ingredients").put("name", "Bo");
			rows(root, "ingredients").get(1).put("name", "Bò");
		});
		assertThat(loader(data).load().ingredients()).hasSize(222);
	}


	@Test
	void checksExactDatabaseDecimalBoundsWithoutRoundingOrTrailingZeroPenalty() throws Exception {
		for (String value : List.of("0", "-1", "0.5", "1000000000000000000000000")) {
			assertInvalid(
					changed("catalog.json",
							root -> first(root, "ingredients").put("currentPrice", new BigDecimal(value))),
					"currentPrice");
			assertInvalid(
					changed("catalog.json", root -> first(root, "dishes").put("standardPrice", new BigDecimal(value))),
					"standardPrice");
		}
		for (String value : List.of("0", "-1", "0.0000001", "1000000000000000000")) {
			assertInvalid(changed("catalog.json",
					root -> first(first(root, "dishes"), "recipe").put("standardQuantity", new BigDecimal(value))),
					"standardQuantity");
		}
		var validator = new CatalogSeedValidator();
		assertThat(validator.validNumber(new BigDecimal("0.000001"), 6)).isTrue();
		assertThat(validator.validNumber(new BigDecimal("999999999999999999.999999"), 6)).isTrue();
		assertThat(validator.validNumber(new BigDecimal("999999999999999999999999.000"), 0)).isTrue();
		assertThat(validator.validNumber(new BigDecimal("0.000001000000"), 6)).isTrue();
	}


	@Test
	void rejectsIncompleteOrInconsistentAuditEvenWithValidCatalog() throws Exception {
		assertInvalid(changed("provenance.json", root -> rows(root, "rows").removeLast()), "rows");
		assertInvalid(changed("provenance.json", root -> rows(root, "rows").get(1).put("sourceRecord", 1)),
				"sourceRecord");
		assertInvalid(changed("provenance.json", root -> first(root, "rows").put("dishKey", "orphan")), "dishKey");
		assertInvalid(changed("provenance.json", root -> root.put("sourceSha256", "0".repeat(64))), "sourceSha256");
		assertInvalid(changed("provenance.json", root -> rows(root, "rows").get(1).put("decisions", List.of())),
				"decisions");
		assertInvalid(changed("provenance.json", root -> first(root, "rows").put("original", List.of("incomplete"))),
				"original");
		assertInvalid(changed("provenance.json", root -> first(root, "ingredientDecisions").put("sampleUnitPrice", 1)),
				"sampleUnitPrice");
		assertInvalid(changed("provenance.json",
				root -> first(root, "ingredientDecisions").put("aliases", List.of("Cà chua"))), "aliases");
		assertInvalid(
				changed("provenance.json", root -> first(first(root, "rows"), "decisions").put("after", List.of())),
				"after");
		assertInvalid(changed("provenance.json", root -> objectPolicy(root).put("originalPriceReviews", 51)),
				"originalPriceReviews");
		assertInvalid(changed("provenance.json", root -> objectPrices(root).remove("mixed-salad")), "dishPrices");
	}


	@Test
	void rejectsDishPriceReviewDispositionAndAfterDrift() throws Exception {
		assertInvalid(changed("provenance.json", root -> price(root, "mixed-salad").put("disposition", "RETAINED")),
				"disposition");
		assertInvalid(changed("provenance.json", root -> price(root, "mixed-salad").put("recipeCost", 1)),
				"recipeCost");
		assertInvalid(changed("provenance.json", root -> price(root, "mixed-salad").put("standardPrice", 1)),
				"standardPrice");
		assertInvalid(
				changed("provenance.json", root -> first(first(root, "rows"), "decisions").put("before", "different")),
				"before");
		assertInvalid(changed("provenance.json", root -> first(first(root, "rows"), "decisions").put("reason", " ")),
				"reason");
		assertInvalid(
				changed("provenance.json", root -> first(first(root, "rows"), "decisions").put("kind", "UNKNOWN")),
				"kind");
		assertInvalid(changed("provenance.json",
				root -> rows(root, "rows").get(16).put("decisions", rows(rows(root, "rows").get(16), "decisions")
						.stream().filter(d -> !"dishKey".equals(d.get("field"))).toList())),
				"merged");
	}


	@Test
	void acceptsExactRepresentableQuantitiesAtValidatedBoundary() throws Exception {
		for (String token : List.of("0.000001", "0.000001000000", "999999999999999999.999999")) {
			BigDecimal quantity = new BigDecimal(token);
			var data = changed("catalog.json",
					root -> first(first(root, "dishes"), "recipe").put("standardQuantity", quantity));
			var audit = object(data.get("provenance.json"));
			var recipeDecision = first(first(audit, "rows"), "decisions");
			@SuppressWarnings("unchecked")
			var recipe = (List<java.util.Map<String, Object>>) recipeDecision.get("after");
			recipe.getFirst().put("standardQuantity", quantity);
			price(audit, "mixed-salad").put("recipeCost",
					new BigDecimal("37440").add(quantity.multiply(new BigDecimal("30"))));
			data.put("provenance.json", JSON.writeValueAsBytes(audit));
			rehash(data);
			assertThat(loader(data).load().dishes().getFirst().recipe().getFirst().standardQuantity())
					.isEqualByComparingTo(token);
		}
	}


	@Test
	void immutableAuditCollectionsDoNotLeakAndPureValidatorRejectsInvalidCopies() throws Exception {
		var dataset = loader(resources()).readDataset();
		var aliases = new ArrayList<>(dataset.provenance().ingredientDecisions().getFirst().aliases());
		var copied = dataset.provenance().ingredientDecisions().getFirst().toBuilder().aliases(aliases).build();
		aliases.clear();
		assertThat(copied.aliases()).isNotEmpty();
		assertThatThrownBy(() -> dataset.provenance().pricePolicy().dishPrices().clear())
				.isInstanceOf(UnsupportedOperationException.class);
		var recipe = (CatalogSeedDataset.RecipeValue) dataset.provenance().rows().getFirst().decisions().getFirst()
				.after();
		assertThatThrownBy(() -> recipe.value().clear()).isInstanceOf(UnsupportedOperationException.class);
		var invalid = dataset.toBuilder().manifest(dataset.manifest().toBuilder().version("catalog-v2").build())
				.build();
		assertThatThrownBy(() -> new CatalogSeedValidator().validate(invalid))
				.isInstanceOf(InvalidCatalogSeedException.class).hasMessageContaining("version");
	}


	@Test
	void pureValidatorRejectsWrongAuditVariantEvenWhenItContainsNull() throws Exception {
		var dataset = loader(resources()).readDataset();
		var sourceRows = new ArrayList<>(dataset.provenance().rows());
		var row = sourceRows.getFirst();
		var decisions = new ArrayList<>(row.decisions());
		decisions.set(0, decisions.getFirst().toBuilder().after(new CatalogSeedDataset.TextValue(null)).build());
		sourceRows.set(0, row.toBuilder().decisions(decisions).build());
		var invalid = dataset.toBuilder().provenance(dataset.provenance().toBuilder().rows(sourceRows).build()).build();
		assertThatThrownBy(() -> new CatalogSeedValidator().validate(invalid))
				.isInstanceOf(InvalidCatalogSeedException.class).hasMessageContaining("after");
	}


	@Test
	void pureValidatorCannotAcceptMissingHashEvidenceWithMatchingDeclarations() throws Exception {
		var dataset = loader(resources()).readDataset();
		var manifest = dataset.manifest().toBuilder().catalogSha256(null).provenanceSha256(null)
				.datasetChecksum(CatalogSeedLoader.checksum(null, null)).build();
		var invalid = dataset.toBuilder().manifest(manifest).hashes(new CatalogSeedDataset.HashEvidence(null, null))
				.build();
		assertThatThrownBy(() -> new CatalogSeedValidator().validate(invalid))
				.isInstanceOf(InvalidCatalogSeedException.class).hasMessageContaining("Sha256");
	}


	@Test
	void aggregatesDeterministicSafeIssues() throws Exception {
		var data = changed("catalog.json", root -> {
			first(root, "ingredients").put("currentPrice", 0);
			first(root, "dishes").put("available", false);
		});
		var first = failure(data);
		assertThat(first.issues()).hasSizeGreaterThanOrEqualTo(2);
		assertThat(first.issues()).isEqualTo(failure(data).issues());
		assertThat(first.getMessage()).contains("catalog.json", "abalone", "currentPrice", "mixed-salad", "available");
		assertThatThrownBy(() -> first.issues().clear()).isInstanceOf(UnsupportedOperationException.class);
	}


	@SuppressWarnings("unchecked")
	private static java.util.Map<String, Object> objectCounts(java.util.Map<String, Object> root) {
		return (java.util.Map<String, Object>) root.get("counts");
	}


	@SuppressWarnings("unchecked")
	private static java.util.Map<String, Object> objectPolicy(java.util.Map<String, Object> root) {
		return (java.util.Map<String, Object>) root.get("pricePolicy");
	}


	@SuppressWarnings("unchecked")
	private static java.util.Map<String, Object> objectPrices(java.util.Map<String, Object> root) {
		return (java.util.Map<String, Object>) objectPolicy(root).get("dishPrices");
	}


	@SuppressWarnings("unchecked")
	private static java.util.Map<String, Object> price(java.util.Map<String, Object> root, String key) {
		return (java.util.Map<String, Object>) objectPrices(root).get(key);
	}
}
