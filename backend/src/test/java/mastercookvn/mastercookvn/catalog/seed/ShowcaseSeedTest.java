package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShowcaseSeedTest {
	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final OperationsSeed operations = loader.loadOperations();


	@Test
	void packagedShowcaseUsesOnlyDishesWithAnImage() {
		var seed = loader.loadShowcase(catalog, operations);
		var withImage = catalog.dishes().stream().filter(dish -> dish.externalImageUrl() != null)
				.map(dish -> CatalogSeedIds.id("dish", dish.key())).collect(Collectors.toSet());

		assertThat(seed.menuSets()).isNotEmpty().allSatisfy(set -> assertThat(withImage).containsAll(set.dishIds()));
		assertThat(seed.orders()).isNotEmpty();
		assertThat(seed.checksum()).isNotEqualTo(operations.checksum());
	}


	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			"showcase-v1"               | "showcase-v2"
			"small-shrimp-sesbania-salad" | "missing-dish"
			"Bộ chén đũa muỗng"         | "Ghế tiệc"
			"0918000012"                | "0918000001"
			"Rạp che và bạt sân"        | "Karaoke"
			"Set cưới sang trọng"       | "Set cưới truyền thống"
			"0900000102"                | "0900000101"
			"setupTables": 15           | "setupTables": 31
			"2027-03-07T10:00:00+07:00" | "2026-12-24T10:00:00+07:00"
			"2027-03-07T14:00:00+07:00" | "2027-03-07T09:00:00+07:00"
			"2027-03-07T14:00:00+07:00" | "07/03/2027"
			"quantity": 10              | "quantity": 0
			""", quoteCharacter = '`')
	void rejectsChangesThatWouldContradictTheOtherDatasets(String original, String replacement) {
		var source = new String(loader.bytes("showcase.json"), StandardCharsets.UTF_8);
		assertThat(source).contains(original);
		var invalid = new CatalogSeedLoader(new ClassLoader(ShowcaseSeedTest.class.getClassLoader()) {
			@Override
			public InputStream getResourceAsStream(String name) {
				return "catalog-seed/v1/showcase.json".equals(name)
						? new ByteArrayInputStream(
								source.replace(original, replacement).getBytes(StandardCharsets.UTF_8))
						: super.getResourceAsStream(name);
			}
		});

		assertThatThrownBy(() -> invalid.loadShowcase(catalog, operations))
				.isInstanceOf(InvalidCatalogSeedException.class).hasMessageContaining("showcase.json");
	}


	@Test
	void everyMealRefersToAPackagedMenuSet() {
		var seed = loader.loadShowcase(catalog, operations);
		var sets = seed.menuSets().stream().map(ShowcaseSeed.MenuSet::id).toArray(UUID[]::new);

		assertThat(seed.orders()).flatExtracting(ShowcaseSeed.Order::meals).extracting(ShowcaseSeed.Meal::menuSetId)
				.isSubsetOf(sets);
	}
}
