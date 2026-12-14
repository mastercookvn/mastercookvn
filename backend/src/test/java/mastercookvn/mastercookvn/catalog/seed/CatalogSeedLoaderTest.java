package mastercookvn.mastercookvn.catalog.seed;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogSeedLoaderTest {
	static final JsonMapper JSON = new JsonMapper();

	@Test
	void validatesPackagedDatasetWithoutExternalServices() {
		var seed = new CatalogSeedLoader().load();
		assertThat(seed.family()).isEqualTo("catalog");
		assertThat(seed.version()).isEqualTo("catalog-v1");
		assertThat(seed.checksum()).isEqualTo("9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796");
		assertThat(seed.categories()).hasSize(5);
		assertThat(seed.ingredients()).hasSize(222);
		assertThat(seed.dishes()).hasSize(195);
		assertThat(seed.counts().recipeLines()).isEqualTo(1507);
	}


	@Test
	void loadsOnlyPackagedResourcesOutsideCheckout(@TempDir Path directory) throws Exception {
		for (var entry : resources().entrySet()) {
			Path target = directory.resolve("catalog-seed/v1/" + entry.getKey());
			Files.createDirectories(target.getParent());
			Files.write(target, entry.getValue());
		}
		try (var isolated = new java.net.URLClassLoader(new java.net.URL[]{directory.toUri().toURL()}, null)) {
			assertThat(new CatalogSeedLoader(isolated).load().dishes()).hasSize(195);
		}
		assertThat(Files.exists(directory.resolve("dish.csv"))).isFalse();
	}


	@Test
	void rejectsMissingMalformedAndUnknownResourcesSafely() throws Exception {
		for (String file : List.of("manifest.json", "catalog.json", "provenance.json")) {
			var missing = resources();
			missing.remove(file);
			assertInvalid(missing, file);
			var malformed = resources();
			malformed.put(file, fixture("malformed.json"));
			if (!file.equals("manifest.json")) {
				rehash(malformed);
			}
			var error = failure(malformed);
			assertThat(error.getMessage()).contains(file).doesNotContain("PRIVATE_RAW_SENTINEL");
			assertThat(error.getCause()).isNotNull();
			assertThat(stackTrace(error)).doesNotContain("PRIVATE_RAW_SENTINEL");
		}
		assertInvalid(changed("catalog.json", root -> root.put("misspelled", true)), "misspelled");
	}


	@Test
	void rejectsAllHashEvidenceMismatchesBeforeParsingContent() throws Exception {
		for (String file : List.of("catalog.json", "provenance.json")) {
			var data = resources();
			data.put(file, fixture("malformed.json"));
			assertInvalid(data, file, "sha256");
		}
		for (String field : List.of("catalogSha256", "provenanceSha256", "datasetChecksum")) {
			var data = changed("manifest.json", root -> root.put(field, "0".repeat(64)));
			assertInvalid(data, field);
		}
	}


	@Test
	void rejectsUnknownMissingNullAndWrongTypedFields() throws Exception {
		for (String field : List.of("name", "active", "sortOrder", "key")) {
			assertInvalid(changed("catalog.json", root -> first(root, "categories").remove(field)), field);
			assertInvalid(changed("catalog.json", root -> first(root, "categories").put(field, null)), field);
		}
		for (Object value : List.of("500", true, List.of(500))) {
			assertInvalid(changed("catalog.json", root -> first(root, "ingredients").put("currentPrice", value)),
					"currentPrice");
		}
		assertInvalid(changed("catalog.json", root -> first(root, "categories").put("active", "true")), "active");
		assertInvalid(changed("catalog.json", root -> first(root, "categories").put("sortOrder", 1.1)), "sortOrder");
		assertInvalid(changed("catalog.json", root -> first(root, "ingredients").put("name", 123)), "name");
		assertInvalid(changed("provenance.json", root -> first(root, "rows").put("unexpected", true)), "unexpected");
	}


	@Test
	void retainsExactDecimalTokensAndNeverCoercesQuotedNumbers() throws Exception {
		for (String token : List.of("0.000001", "0.000001000000", "999999999999999999.999999")) {
			var data = changed("catalog.json", root -> first(first(root, "dishes"), "recipe").put("standardQuantity",
					new java.math.BigDecimal(token)));
			assertThat(loader(data).readDataset().catalog().dishes().getFirst().recipe().getFirst().standardQuantity())
					.isEqualByComparingTo(token);
		}
		assertInvalid(
				changed("catalog.json",
						root -> first(first(root, "dishes"), "recipe").put("standardQuantity", "0.000001")),
				"standardQuantity");
	}


	@Test
	void rejectsDuplicatePropertiesAndTrailingJsonTokens() throws Exception {
		for (String suffix : List.of(", \"categories\": []}", "} {}")) {
			var data = resources();
			String catalog = new String(data.get("catalog.json"), StandardCharsets.UTF_8).stripTrailing();
			data.put("catalog.json",
					(catalog.substring(0, catalog.length() - 1) + suffix).getBytes(StandardCharsets.UTF_8));
			rehash(data);
			assertInvalid(data, "catalog.json", "json");
		}
	}


	@Test
	void rejectsStructuralAuditErrorsIncludingMalformedAfterTypes() throws Exception {
		for (String field : List.of("field", "before", "after", "kind", "reason")) {
			assertInvalid(changed("provenance.json", root -> first(first(root, "rows"), "decisions").remove(field)),
					field);
		}
		for (Object after : List.of(true, java.util.Map.of("secret", "PRIVATE_RAW_SENTINEL"))) {
			var error = failure(
					changed("provenance.json", root -> first(first(root, "rows"), "decisions").put("after", after)));
			assertThat(error.getMessage()).contains("after").doesNotContain("PRIVATE_RAW_SENTINEL");
		}
		assertInvalid(changed("catalog.json", root -> first(root, "dishes").remove("description")), "description");
		assertInvalid(changed("catalog.json", root -> first(root, "dishes").put("externalImageUrl", 123)),
				"externalImageUrl");
	}


	static Map<String, byte[]> resources() throws Exception {
		Map<String, byte[]> result = new HashMap<>();
		for (String file : List.of("manifest.json", "catalog.json", "provenance.json")) {
			try (var input = CatalogSeedLoaderTest.class.getResourceAsStream("/catalog-seed/v1/" + file)) {
				result.put(file, input.readAllBytes());
			}
		}
		return result;
	}


	static byte[] fixture(String file) throws Exception {
		try (var input = CatalogSeedLoaderTest.class.getResourceAsStream("/catalog-seed-fixtures/" + file)) {
			return input.readAllBytes();
		}
	}


	@SuppressWarnings("unchecked")
	static Map<String, Object> object(byte[] bytes) {
		return JSON.readValue(bytes, Map.class);
	}


	@SuppressWarnings("unchecked")
	static List<Map<String, Object>> rows(Map<String, Object> root, String field) {
		return (List<Map<String, Object>>) root.get(field);
	}


	static Map<String, Object> first(Map<String, Object> root, String field) {
		return rows(root, field).getFirst();
	}


	static Map<String, byte[]> changed(String file, Consumer<Map<String, Object>> change) throws Exception {
		var data = resources();
		var root = object(data.get(file));
		change.accept(root);
		data.put(file, JSON.writeValueAsBytes(root));
		if (!file.equals("manifest.json")) {
			rehash(data);
		}
		return data;
	}


	static void rehash(Map<String, byte[]> data) throws Exception {
		var manifest = object(data.get("manifest.json"));
		String catalog = sha(data.get("catalog.json"));
		String provenance = sha(data.get("provenance.json"));
		manifest.put("catalogSha256", catalog);
		manifest.put("provenanceSha256", provenance);
		manifest.put("datasetChecksum",
				sha(("catalog-v1\n" + catalog + "\n" + provenance + "\n").getBytes(StandardCharsets.UTF_8)));
		data.put("manifest.json", JSON.writeValueAsBytes(manifest));
	}


	static String sha(byte[] bytes) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
	}


	static CatalogSeedLoader loader(Map<String, byte[]> data) {
		return new CatalogSeedLoader(new ClassLoader(null) {
			@Override
			public InputStream getResourceAsStream(String name) {
				byte[] bytes = data.get(name.replace("catalog-seed/v1/", ""));
				return bytes == null ? null : new ByteArrayInputStream(bytes);
			}
		});
	}


	static InvalidCatalogSeedException failure(Map<String, byte[]> data) {
		try {
			loader(data).load();
			throw new AssertionError("Expected invalid dataset");
		} catch (InvalidCatalogSeedException exception) {
			return exception;
		}
	}


	static void assertInvalid(Map<String, byte[]> data, String... fragments) {
		assertThatThrownBy(() -> loader(data).load()).isInstanceOf(InvalidCatalogSeedException.class)
				.hasMessageContainingAll(fragments);
	}


	private static String stackTrace(Throwable exception) {
		var writer = new java.io.StringWriter();
		exception.printStackTrace(new java.io.PrintWriter(writer));
		return writer.toString();
	}
}
