package mastercookvn.mastercookvn.catalog.seed;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.beans.factory.ObjectProvider;

class OperationsSeedTest {
	@Test
	void packagedDataIsValid() {
		var seed = new CatalogSeedLoader().loadOperations();
		assertEquals(4, seed.equipment().size());
		assertEquals(11, seed.staff().size());
		assertEquals(3, seed.services().size());
		assertEquals("operations-v1", seed.version());
	}


	@Test
	void validatedSnapshotCannotBeConstructedOrMutatedByCallers() {
		assertTrue(java.util.Arrays.stream(OperationsSeed.class.getDeclaredConstructors())
				.allMatch(constructor -> java.lang.reflect.Modifier.isPrivate(constructor.getModifiers())));
		var seed = new CatalogSeedLoader().loadOperations();
		assertThrows(UnsupportedOperationException.class, () -> seed.equipment().clear());
		assertThrows(UnsupportedOperationException.class, () -> seed.staff().clear());
		assertThrows(UnsupportedOperationException.class, () -> seed.services().clear());
	}


	@Test
	void rejectsDuplicatesUnknownEnumsNegativeValuesAndInvalidStock() {
		String original = new String(new CatalogSeedLoader().bytes("operations.json"), StandardCharsets.UTF_8);
		for (String changed : new String[]{original.replace("0918000002", "0918000001"),
				original.replace("Bàn tiệc", "Ghế tiệc"), original.replace("\"COOK\"", "\"CHEF\""),
				original.replace("\"PERSON\"", "\"UNKNOWN\""), original.replace("\"owned\": 500", "\"owned\": -1"),
				original.replace("\"unitPrice\": 800000", "\"unitPrice\": -1"),
				original.replace("\"ready\": 500", "\"ready\": 499"),
				original.replace("\"inUse\": 0", "\"inUse\": 1")}) {
			assertThrows(InvalidCatalogSeedException.class, () -> loader(changed).loadOperations());
		}
	}


	@Test
	void rejectsCanonicallyEquivalentNames() {
		String original = new String(new CatalogSeedLoader().bytes("operations.json"), StandardCharsets.UTF_8);
		for (String changed : new String[]{original.replace("Bàn tiệc", "Ghe\u0302\u0301\u00a0tiệc"),
				original.replace("Trang trí cổng", "Do\u0323n\u00a0de\u0323p"),
				original.replace("Trần Thanh Bình", "Nguye\u0302\u0303n\u00a0Minh An")}) {
			assertThrows(InvalidCatalogSeedException.class, () -> loader(changed).loadOperations());
		}
	}


	@ParameterizedTest
	@ValueSource(strings = {"operations-v1", "9ed3f001-4af4-4444-8000-000000000001", "Ghế tiệc", "cái", "PERSON",
			"Nguyễn Minh An", "0918000001", "PERMANENT", "COOK", "ACTIVE", "Trang trí cổng",
			"Trang trí cổng tiệc; giá minh họa.", "lần"})
	void rejectsNulInTextFields(String text) {
		String original = new String(new CatalogSeedLoader().bytes("operations.json"), StandardCharsets.UTF_8);
		String changed = original.replace("\"" + text + "\"", "\"" + text + "\\u0000\"");
		assertNotEquals(original, changed);
		assertThrows(InvalidCatalogSeedException.class, () -> loader(changed).loadOperations());
	}


	@Test
	@SuppressWarnings("unchecked")
	void invalidOperationsNeverResolvesWriter() {
		String original = new String(new CatalogSeedLoader().bytes("operations.json"), StandardCharsets.UTF_8);
		var loader = loader(original.replace("\"ready\": 500", "\"ready\": 499"));
		ObjectProvider<CatalogSeedApplier> writer = mock(ObjectProvider.class);
		var environment = new MockEnvironment().withProperty("app.seed.catalog.apply", "true");
		var runner = new CatalogSeedRunner(loader, writer, environment);
		assertThrows(InvalidCatalogSeedException.class, () -> runner.run(new DefaultApplicationArguments()));
		verifyNoInteractions(writer);
	}


	private static CatalogSeedLoader loader(String operations) {
		var parent = OperationsSeedTest.class.getClassLoader();
		var resources = new ClassLoader(parent) {
			@Override
			public java.io.InputStream getResourceAsStream(String name) {
				if (name.equals("catalog-seed/v1/operations.json")) {
					return new ByteArrayInputStream(operations.getBytes(StandardCharsets.UTF_8));
				}
				return super.getResourceAsStream(name);
			}
		};
		return new CatalogSeedLoader(resources);
	}
}
