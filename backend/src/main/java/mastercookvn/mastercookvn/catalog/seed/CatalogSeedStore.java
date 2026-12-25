package mastercookvn.mastercookvn.catalog.seed;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Counts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedIds.id;

@Repository
@Profile("seed-catalog")
@ConditionalOnProperty(prefix = "app.seed.catalog", name = "apply", havingValue = "true")
public class CatalogSeedStore {
	private final JdbcTemplate jdbc;

	private final FoodCostSeedStore foodCostStore;

	private final ShowcaseSeedStore showcaseStore;

	public CatalogSeedStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
		this.foodCostStore = new FoodCostSeedStore(jdbc);
		this.showcaseStore = new ShowcaseSeedStore(jdbc);
	}


	public void lockGuard() {
		if (!TransactionSynchronizationManager.isActualTransactionActive() || !TransactionSynchronizationManager
				.hasResource(java.util.Objects.requireNonNull(jdbc.getDataSource()))) {
			throw new IllegalStateException("Catalog seed requires a transaction on its JDBC datasource");
		}
		jdbc.execute("SET LOCAL lock_timeout = '10s'");
		var guard = jdbc.queryForList("SELECT id FROM catalog_seed_guard WHERE id = 1 FOR UPDATE", Integer.class);
		if (guard.size() != 1) {
			throw new IllegalStateException("Catalog seed guard is missing");
		}
	}


	public Optional<Run> findRun(String family) {
		return jdbc
				.query("""
						SELECT version, checksum, category_count, ingredient_count, dish_count, recipe_line_count
						FROM catalog_seed_runs WHERE family = ?
						""",
						(row, index) -> new Run(row.getString("version"), row.getString("checksum"),
								Counts.builder().categories(row.getInt("category_count"))
										.ingredients(row.getInt("ingredient_count")).dishes(row.getInt("dish_count"))
										.recipeLines(row.getInt("recipe_line_count")).build()),
						family)
				.stream().findFirst();
	}


	public void assertBaseDatasets() {
		if (findRun("catalog").isEmpty() || findRun("operations").isEmpty()) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY);
		}
	}


	public void lockCatalog() {
		jdbc.execute("LOCK TABLE dish_categories IN SHARE ROW EXCLUSIVE MODE");
		jdbc.execute("LOCK TABLE ingredients IN SHARE ROW EXCLUSIVE MODE");
		jdbc.execute("LOCK TABLE dishes IN SHARE ROW EXCLUSIVE MODE");
		jdbc.execute("LOCK TABLE recipe_lines IN SHARE ROW EXCLUSIVE MODE");
	}


	public void lockOperations() {
		jdbc.execute("LOCK TABLE equipment_types IN SHARE ROW EXCLUSIVE MODE");
		jdbc.execute("LOCK TABLE staff IN SHARE ROW EXCLUSIVE MODE");
		jdbc.execute("LOCK TABLE services IN SHARE ROW EXCLUSIVE MODE");
	}


	public void assertAccounts() {
		jdbc.execute("LOCK TABLE accounts IN EXCLUSIVE MODE");
		var accounts = java.util.List
				.of(new ExpectedAccount("5c80cb3a-9ff6-4382-b55e-86970b68d1b5", "0909909909", "BRANCH_MANAGER"),
						new ExpectedAccount("4a923c71-b658-4e8d-9f20-167a8c3d502e", "0900000001", "CUSTOMER"),
						new ExpectedAccount("8c1e3a56-27d4-4b90-a681-5ef932dc074b", "0900000002", "CONSULTANT"),
						new ExpectedAccount("f62b190d-83a7-4c51-956e-0d742ab83916", "0900000003", "ACCOUNTANT"),
						new ExpectedAccount("ab5078e2-419c-46d3-8f65-72c190eab834", "0900000004", "STOREKEEPER"),
						new ExpectedAccount("76ec493a-d125-48b0-a397-e85f612c904d", "0900000005", "HR_MANAGER"))
				.stream().sorted(java.util.Comparator.comparing(account -> account.id().toString())).toList();
		for (var account : accounts) {
			assertAccount(account);
		}
		jdbc.execute("LOCK TABLE account_roles IN SHARE MODE");
		jdbc.execute("LOCK TABLE roles IN SHARE MODE");
		for (var account : accounts) {
			var count = jdbc.queryForObject("""
					SELECT count(*) FROM account_roles ar JOIN roles r ON r.id = ar.role_id
					WHERE ar.account_id = ? AND r.code = ?
					""", Integer.class, account.id(), account.role());
			if (count == null || count != 1) {
				throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.ACCOUNT_PREFLIGHT_FAILED);
			}
		}
	}


	private void assertAccount(ExpectedAccount account) {
		var rows = jdbc.queryForList("SELECT phone, status FROM accounts WHERE id = ? FOR UPDATE", account.id());
		if (rows.size() != 1 || !account.phone().equals(rows.getFirst().get("phone"))
				|| !"ACTIVE".equals(rows.getFirst().get("status"))) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.ACCOUNT_PREFLIGHT_FAILED);
		}
	}


	public void assertNoCollisions(OperationsSeed dataset) {
		for (var person : dataset.staff()) {
			var count = jdbc.queryForObject("SELECT count(*) FROM accounts WHERE phone = ?", Integer.class,
					person.phone());
			if (count == null || count != 0) {
				throw new CatalogSeedConflictException(
						CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT);
			}
		}
		assertOperationsCollisions("equipment_types",
				dataset.equipment().stream().map(OperationsSeed.Equipment::id).collect(Collectors.toSet()),
				dataset.equipment().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()),
				Set.of());
		assertOperationsCollisions("staff",
				dataset.staff().stream().map(OperationsSeed.Person::id).collect(Collectors.toSet()),
				dataset.staff().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()),
				dataset.staff().stream().map(OperationsSeed.Person::phone).collect(Collectors.toSet()));
		assertOperationsCollisions("services",
				dataset.services().stream().map(OperationsSeed.Service::id).collect(Collectors.toSet()),
				dataset.services().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()),
				Set.of());
	}


	private void assertOperationsCollisions(String table, Set<UUID> ids, Set<String> names, Set<String> phones) {
		var columns = table.equals("staff") ? "id, name, phone" : "id, name";
		for (var row : jdbc.queryForList("SELECT " + columns + " FROM " + table)) {
			if (ids.contains(row.get("id")) || names.contains(canonical((String) row.get("name")))
					|| (row.get("phone") != null && phones.contains(row.get("phone")))) {
				throw new CatalogSeedConflictException(
						CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT);
			}
		}
	}


	public void insertOperations(OperationsSeed dataset) {
		for (var item : dataset.equipment()) {
			jdbc.update(
					"""
							INSERT INTO equipment_types (id, version, name, unit, basis, rate, reserve, minimum,
							compensation, owned, ready, in_use, damaged, active) VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
							""",
					item.id(), item.name(), item.unit(), item.basis().name(), item.rate(), item.reserve(),
					item.minimum(), item.compensation(), item.owned(), item.ready(), item.inUse(), item.damaged(),
					item.active());
		}
		for (var person : dataset.staff()) {
			jdbc.update(
					"INSERT INTO staff (id, version, name, phone, type, position, status) VALUES (?, 0, ?, ?, ?, ?, ?)",
					person.id(), person.name(), person.phone(), person.type().name(), person.position().name(),
					person.status());
		}
		for (var service : dataset.services()) {
			jdbc.update("""
					INSERT INTO services (id, version, name, description, unit, unit_price, active)
					VALUES (?, 0, ?, ?, ?, ?, ?)
					""", service.id(), service.name(), service.description(), service.unit(), service.unitPrice(),
					service.active());
		}
	}


	public void insertOperationsRun(OperationsSeed dataset) {
		jdbc.update("""
				INSERT INTO catalog_seed_runs (family, version, checksum, applied_at,
				category_count, ingredient_count, dish_count, recipe_line_count)
				VALUES ('operations', ?, ?, current_timestamp, 0, 0, 0, 0)
				""", dataset.version(), dataset.checksum());
	}


	private record ExpectedAccount(UUID id, String phone, String role) {
		ExpectedAccount(String id, String phone, String role) {
			this(UUID.fromString(id), phone, role);
		}
	}


	public void lockFoodCost() {
		foodCostStore.lock();
	}


	public void assertNoCollisions(FoodCostSeed seed, ValidatedCatalogSeed catalog, boolean catalogMissing) {
		foodCostStore.assertNoCollisions(seed, catalog, catalogMissing);
	}


	public void insertFoodCost(FoodCostSeed seed) {
		foodCostStore.insert(seed);
	}


	public void insertFoodCostRun(FoodCostSeed seed) {
		foodCostStore.insertRun(seed);
	}


	public void lockShowcase() {
		lockOperations();
		showcaseStore.lock();
	}


	public void assertNoCollisions(ShowcaseSeed seed) {
		assertNoCollisions(seed.operations());
		showcaseStore.assertNoCollisions(seed);
	}


	public void insertShowcase(ShowcaseSeed seed) {
		insertOperations(seed.operations());
		showcaseStore.insert(seed);
	}


	public void assertNoCollisions(ValidatedCatalogSeed dataset) {
		assertNoCollisions("dish_categories",
				dataset.categories().stream().map(value -> id("category", value.key())).collect(Collectors.toSet()),
				dataset.categories().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
		assertNoCollisions("ingredients",
				dataset.ingredients().stream().map(value -> id("ingredient", value.key())).collect(Collectors.toSet()),
				dataset.ingredients().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
		assertNoCollisions("dishes",
				dataset.dishes().stream().map(value -> id("dish", value.key())).collect(Collectors.toSet()),
				dataset.dishes().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
	}


	private void assertNoCollisions(String table, Set<UUID> ids, Set<String> names) {
		for (var row : jdbc.queryForList("SELECT id, name FROM " + table)) {
			if (ids.contains(row.get("id")) || names.contains(canonical((String) row.get("name")))) {
				throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_CATALOG_CONFLICT);
			}
		}
	}


	static String canonical(String name) {
		return Normalizer.normalize(name, Normalizer.Form.NFC).replaceAll("(?U)[\\s\\p{javaWhitespace}]+", " ").strip()
				.toLowerCase(Locale.ROOT);
	}


	public void insertCatalog(ValidatedCatalogSeed dataset) {
		for (var category : dataset.categories()) {
			jdbc.update("""
					INSERT INTO dish_categories (id, version, name, sort_order, active) VALUES (?, 0, ?, ?, ?)
					""", id("category", category.key()), category.name(), category.sortOrder(), category.active());
		}
		for (var ingredient : dataset.ingredients()) {
			jdbc.update("""
					INSERT INTO ingredients (id, version, name, standard_unit, current_price, active)
					VALUES (?, 0, ?, ?, ?, ?)
					""", id("ingredient", ingredient.key()), ingredient.name(), ingredient.standardUnit(),
					ingredient.currentPrice(), ingredient.active());
		}
		for (var dish : dataset.dishes()) {
			jdbc.update("""
					INSERT INTO dishes (id, version, category_id, name, description, image_id,
					external_image_url, standard_price, available) VALUES (?, 0, ?, ?, ?, NULL, ?, ?, ?)
					""", id("dish", dish.key()), id("category", dish.categoryKey()), dish.name(), dish.description(),
					dish.externalImageUrl(), dish.standardPrice(), dish.available());
		}
		for (var dish : dataset.dishes()) {
			for (var recipe : dish.recipe()) {
				jdbc.update("""
						INSERT INTO recipe_lines (dish_id, ingredient_id, standard_quantity) VALUES (?, ?, ?)
						""", id("dish", dish.key()), id("ingredient", recipe.ingredientKey()),
						recipe.standardQuantity());
			}
		}
	}


	public void insertRun(ValidatedCatalogSeed dataset) {
		jdbc.update("""
				INSERT INTO catalog_seed_runs (family, version, checksum, applied_at,
				category_count, ingredient_count, dish_count, recipe_line_count)
				VALUES (?, ?, ?, current_timestamp, ?, ?, ?, ?)
				""", dataset.family(), dataset.version(), dataset.checksum(), dataset.counts().categories(),
				dataset.counts().ingredients(), dataset.counts().dishes(), dataset.counts().recipeLines());
	}

	public record Run(String version, String checksum, Counts counts) {
	}
}
