package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;

class FoodCostSeedTest {
	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final FoodCostSeed seed = loader.loadFoodCost(catalog);


	@Test
	void packagedDataIsValidAndMatchesDocumentedFoodCostExample() {
		assertThat(seed.version()).isEqualTo("food-cost-v1");
		assertThat(seed.countConvention()).isEqualTo("OMITTED_CATALOG_INGREDIENTS_ZERO");
		assertThat(seed.purchases()).hasSize(4);
		assertThat(seed.periods()).hasSize(3);
		assertThat(seed.orders()).hasSize(2);
		assertThat(seed.proposal().lines()).hasSize(4);
		assertThat(seed.orders()).allSatisfy(order -> {
			assertThat(order.channel()).isEqualTo(OrderChannel.ON_BEHALF);
			assertThat(order.createdById()).isEqualTo(UUID.fromString("8c1e3a56-27d4-4b90-a681-5ef932dc074b"));
		});
		var septemberLines = seed.inventoryLines(YearMonth.of(2026, 9));
		assertThat(septemberLines).hasSize(catalog.ingredients().size());
		assertThat(septemberLines).filteredOn(line -> line.ingredientKey().equals("salt")).singleElement()
				.satisfies(line -> {
					assertThat(line.openingQuantity()).isEqualByComparingTo("0");
					assertThat(line.purchasedQuantity()).isEqualByComparingTo("0");
					assertThat(line.closingQuantity()).isEqualByComparingTo("0");
					assertThat(line.averageUnitPrice()).isEqualByComparingTo("0");
					assertThat(line.closingValue()).isEqualByComparingTo("0");
					assertThat(line.consumptionCost()).isEqualByComparingTo("0");
				});

		var september = seed.periods().getFirst();
		assertThat(september.month().toString()).isEqualTo("2026-09");
		assertThat(september.dishRevenue()).isEqualByComparingTo("0");
		assertThat(september.actualFoodCost()).isNull();
		assertThat(september.consumptionCost()).isEqualByComparingTo("0");

		var october = seed.periods().get(1);
		assertThat(october.month().toString()).isEqualTo("2026-10");
		assertThat(october.dishRevenue()).isEqualByComparingTo("20000000");
		assertThat(october.consumptionCost()).isEqualByComparingTo("7000000");
		assertThat(october.actualFoodCost()).isEqualByComparingTo("0.35");
		assertThat(october.ingredientProfit()).isEqualByComparingTo("13000000");

		var november = seed.periods().get(2);
		assertThat(november.month().toString()).isEqualTo("2026-11");
		assertThat(november.dishRevenue()).isEqualByComparingTo("24000000");
		assertThat(november.consumptionCost()).isEqualByComparingTo("2160000");
		assertThat(november.actualFoodCost()).isEqualByComparingTo("0.09");
		assertThat(november.ingredientProfit()).isEqualByComparingTo("21840000");
		var chicken = seed.inventoryLines(november.month()).stream()
				.filter(line -> line.ingredientKey().equals("chicken")).findFirst().orElseThrow();
		assertThat(chicken.openingQuantity()).isEqualByComparingTo("10000");
		assertThat(chicken.openingValue()).isEqualByComparingTo("600000");
		assertThat(chicken.purchasedQuantity()).isEqualByComparingTo("30000");
		assertThat(chicken.purchasedValue()).isEqualByComparingTo("2100000");
		assertThat(chicken.closingQuantity()).isEqualByComparingTo("8000");
		assertThat(chicken.averageUnitPrice()).isEqualByComparingTo("67.5");
		assertThat(chicken.closingValue()).isEqualByComparingTo("540000");
		assertThat(chicken.consumptionCost()).isEqualByComparingTo("2160000");

		assertThat(seed.acceptance().sourcePeriodMonth().toString()).isEqualTo("2026-10");
		assertThat(seed.acceptance().targetFoodCost()).isEqualByComparingTo("0.35");
		assertThat(seed.acceptance().effectiveAt()).isEqualTo(seed.settings().effectiveAt());
		assertThat(seed.proposal().month().toString()).isEqualTo("2026-12");
		assertThat(seed.proposal().lines())
				.extracting(FoodCostSeed.ProposalLine::ingredientKey, FoodCostSeed.ProposalLine::previousPrice,
						FoodCostSeed.ProposalLine::proposedPrice, FoodCostSeed.ProposalLine::status)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("chicken", new java.math.BigDecimal("100"),
								new java.math.BigDecimal("71"),
								mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision.ACCEPTED),
						org.assertj.core.groups.Tuple.tuple("white-rice", new java.math.BigDecimal("20"),
								new java.math.BigDecimal("24"),
								mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision.ADJUSTED),
						org.assertj.core.groups.Tuple.tuple("oil", new java.math.BigDecimal("40"),
								new java.math.BigDecimal("44"),
								mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision.SKIPPED),
						org.assertj.core.groups.Tuple.tuple("salt", new java.math.BigDecimal("8"),
								new java.math.BigDecimal("8"), null));
		assertThat(seed.proposal().lines()).extracting(FoodCostSeed.ProposalLine::ingredientKey)
				.doesNotContain("pork-belly");
	}


	@Test
	void validatedSnapshotCannotBeConstructedOrMutatedByCallers() {
		assertThat(Arrays.stream(FoodCostSeed.class.getDeclaredConstructors())
				.allMatch(constructor -> java.lang.reflect.Modifier.isPrivate(constructor.getModifiers()))).isTrue();
		assertThatThrownBy(() -> seed.orders().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> seed.purchases().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> seed.periods().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> seed.proposal().lines().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> seed.inventoryLines(seed.periods().getFirst().month()).clear())
				.isInstanceOf(UnsupportedOperationException.class);
	}


	@Test
	void rejectsInvalidContractValuesBeforeAnyDatabaseAccess() {
		for (String changed : List.of("\"version\": \"food-cost-v1\"",
				"\"countConvention\": \"OMITTED_CATALOG_INGREDIENTS_ZERO\"", "\"channel\": \"ON_BEHALF\"",
				"\"quantity\": 70000", "\"consumptionCost\": 2160000", "\"proposedPrice\": 71",
				"\"sourceCloseKey\": \"9ed3f004-4af4-4444-8000-000000000031\"", "\"dishAmount\": 20000000",
				"\"quantity\": 8000", "\"dishKey\": \"ear-papaya-crackers\"", "\"unitPrice\": 60",
				"\"targetFoodCost\": 0.35")) {
			String original = new String(new CatalogSeedLoader().bytes("food-cost.json"), StandardCharsets.UTF_8);
			String replacement = switch (changed) {
				case "\"version\": \"food-cost-v1\"" -> "\"version\": \"food-cost-v2\"";
				case "\"countConvention\": \"OMITTED_CATALOG_INGREDIENTS_ZERO\"" ->
					"\"countConvention\": \"IMPLICIT_ANY\"";
				case "\"channel\": \"ON_BEHALF\"" -> "\"channel\": \"ONLINE\"";
				case "\"quantity\": 70000" -> "\"quantity\": 0";
				case "\"consumptionCost\": 2160000" -> "\"consumptionCost\": 2160001";
				case "\"proposedPrice\": 71" -> "\"proposedPrice\": 72";
				case "\"sourceCloseKey\": \"9ed3f004-4af4-4444-8000-000000000031\"" ->
					"\"sourceCloseKey\": \"9ed3f004-4af4-4444-8000-000000000032\"";
				case "\"dishAmount\": 20000000" -> "\"dishAmount\": 20000500";
				case "\"quantity\": 8000" -> "\"quantity\": 50000";
				case "\"dishKey\": \"ear-papaya-crackers\"" -> "\"dishKey\": \"missing-dish\"";
				case "\"unitPrice\": 60" -> "\"unitPrice\": -1";
				default -> "\"targetFoodCost\": -0.1";
			};
			String invalid = original.replace(changed, replacement);
			assertThat(invalid).as(changed).isNotEqualTo(original);
			assertThatThrownBy(() -> loader(invalid).loadFoodCost(catalog))
					.isInstanceOf(InvalidCatalogSeedException.class);
		}
	}


	@Test
	void rejectsOmittedCountForIngredientWithActivity() {
		String original = new String(new CatalogSeedLoader().bytes("food-cost.json"), StandardCharsets.UTF_8);
		String chickenCount = "        {\n          \"ingredientKey\": \"chicken\",\n          \"quantity\": 10000,\n"
				+ "          \"notes\": \"Tồn demo cuối tháng 9.\"\n        }\n";
		String withoutCount = original.replace(chickenCount, "");
		assertThat(withoutCount).isNotEqualTo(original);
		assertThatThrownBy(() -> loader(withoutCount).loadFoodCost(catalog))
				.isInstanceOf(InvalidCatalogSeedException.class).hasMessageContaining("explicit count required");
	}


	@Test
	@SuppressWarnings("unchecked")
	void invalidFoodCostNeverResolvesWriter() {
		var mockLoader = mock(CatalogSeedLoader.class);
		var operations = new CatalogSeedLoader().loadOperations();
		when(mockLoader.load()).thenReturn(catalog);
		when(mockLoader.loadOperations()).thenReturn(operations);
		when(mockLoader.loadFoodCost(catalog))
				.thenThrow(new InvalidCatalogSeedException(List.of("food-cost.json [$] version: invalid")));
		ObjectProvider<CatalogSeedApplier> writer = mock(ObjectProvider.class);
		var runner = new CatalogSeedRunner(mockLoader, writer,
				new MockEnvironment().withProperty("app.seed.catalog.apply", "true"));
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
				.isInstanceOf(InvalidCatalogSeedException.class);
		verifyNoInteractions(writer);
	}


	private static CatalogSeedLoader loader(String foodCost) {
		var parent = FoodCostSeedTest.class.getClassLoader();
		var resources = new ClassLoader(parent) {
			@Override
			public java.io.InputStream getResourceAsStream(String name) {
				if (name.equals("catalog-seed/v1/food-cost.json")) {
					return new ByteArrayInputStream(foodCost.getBytes(StandardCharsets.UTF_8));
				}
				return super.getResourceAsStream(name);
			}
		};
		return new CatalogSeedLoader(resources);
	}
}
