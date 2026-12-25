package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.catalog.seed.ShowcaseSeed.Meal;
import mastercookvn.mastercookvn.catalog.seed.ShowcaseSeed.MenuSet;
import mastercookvn.mastercookvn.catalog.seed.ShowcaseSeed.Order;
import org.springframework.jdbc.core.JdbcTemplate;

final class ShowcaseSeedStore {
	private static final UUID CONSULTANT = UUID.fromString("8c1e3a56-27d4-4b90-a681-5ef932dc074b");

	private static final int PEOPLE_PER_TABLE = 10;

	private static final BigDecimal MONEY_ROUNDING_UNIT = BigDecimal.valueOf(500);

	private final JdbcTemplate jdbc;

	ShowcaseSeedStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	void lock() {
		for (var table : List.of("menu_sets", "menu_set_dishes", "customers", "orders", "meals", "meal_dishes",
				"meal_services", "meal_prices")) {
			jdbc.execute("LOCK TABLE " + table + " IN SHARE ROW EXCLUSIVE MODE");
		}
	}


	void assertNoCollisions(ShowcaseSeed seed) {
		var names = seed.menuSets().stream().map(set -> CatalogSeedStore.canonical(set.name()))
				.collect(Collectors.toSet());
		for (var name : jdbc.queryForList("SELECT name FROM menu_sets", String.class)) {
			requireNone(names.contains(CatalogSeedStore.canonical(name)) ? 1 : 0);
		}
		for (var set : seed.menuSets()) {
			requireNone(count("SELECT count(*) FROM menu_sets WHERE id = ?", set.id()));
			for (var dish : set.dishIds()) {
				requireNone(1 - count("""
						SELECT count(*) FROM dishes JOIN dish_categories ON dish_categories.id = dishes.category_id
						WHERE dishes.id = ? AND dishes.available AND dish_categories.active
						""", dish));
			}
		}
		for (var order : seed.orders()) {
			var customer = order.customer();
			requireNone(
					count("SELECT count(*) FROM customers WHERE id = ? OR phone = ?", customer.id(), customer.phone()));
			requireNone(count("SELECT count(*) FROM accounts WHERE phone = ?", customer.phone()));
			requireNone(count("SELECT count(*) FROM orders WHERE id = ? OR code = ?", order.id(), order.code()));
			for (var meal : order.meals()) {
				requireNone(count("SELECT count(*) FROM meals WHERE id = ?", meal.id()));
			}
		}
	}


	void insert(ShowcaseSeed seed) {
		seed.menuSets().forEach(this::insertMenuSet);
		for (var order : seed.orders()) {
			insertOrder(order);
			for (var meal : order.meals()) {
				insertMeal(order, meal);
			}
		}
		jdbc.update("""
				INSERT INTO catalog_seed_runs (family, version, checksum, applied_at,
				category_count, ingredient_count, dish_count, recipe_line_count)
				VALUES ('showcase', ?, ?, current_timestamp, 0, 0, 0, 0)
				""", seed.version(), seed.checksum());
	}


	private void insertMenuSet(MenuSet set) {
		jdbc.update("INSERT INTO menu_sets (id, version, name, description, available) VALUES (?, 0, ?, ?, true)",
				set.id(), set.name(), set.description());
		for (int index = 0; index < set.dishIds().size(); index++) {
			jdbc.update("INSERT INTO menu_set_dishes (menu_set_id, dish_id, sort_order) VALUES (?, ?, ?)", set.id(),
					set.dishIds().get(index), index);
		}
	}


	private void insertOrder(Order order) {
		var customer = order.customer();
		jdbc.update("INSERT INTO customers (id, version, name, phone, contact_address) VALUES (?, 0, ?, ?, ?)",
				customer.id(), customer.name(), customer.phone(), customer.contactAddress());
		jdbc.update("""
				INSERT INTO orders (id, version, code, customer_id, created_by_id, channel, status, created_at, notes)
				VALUES (?, 0, ?, ?, ?, 'ON_BEHALF', 'PENDING', ?, ?)
				""", order.id(), order.code(), customer.id(), CONSULTANT, order.createdAt(), order.notes());
	}


	private void insertMeal(Order order, Meal meal) {
		jdbc.update("""
				INSERT INTO meals (id, version, order_id, event_type, address, starts_at, ends_at,
				original_serving_tables, serving_tables, setup_tables, setup_chairs, contact_name,
				contact_phone, status, status_updated_by_id, status_updated_at, notes)
				VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PLANNED', ?, ?, ?)
				""", meal.id(), order.id(), meal.eventType(), meal.address(), meal.startsAt(), meal.endsAt(),
				meal.servingTables(), meal.servingTables(), meal.setupTables(), meal.setupTables() * PEOPLE_PER_TABLE,
				order.customer().name(), order.customer().phone(), CONSULTANT, order.createdAt(), meal.notes());
		var dishes = jdbc.queryForList("SELECT dish_id FROM menu_set_dishes WHERE menu_set_id = ? ORDER BY sort_order",
				UUID.class, meal.menuSetId());
		for (var dish : dishes) {
			jdbc.update("""
					INSERT INTO meal_dishes (id, version, meal_id, dish_id, dish_name_snapshot,
					standard_unit_price_snapshot) SELECT ?, 0, ?, id, name, standard_price FROM dishes WHERE id = ?
					""", derivedId("meal-dish", meal.id(), dish), meal.id(), dish);
		}
		for (var line : meal.services()) {
			requireNone(1 - jdbc.update("""
					INSERT INTO meal_services (id, version, meal_id, service_id, name_snapshot, unit_snapshot,
					quantity, unit_price_snapshot) SELECT ?, 0, ?, id, name, unit, ?, unit_price
					FROM services WHERE id = ? AND active
					""", derivedId("meal-service", meal.id(), line.serviceId()), meal.id(), line.quantity(),
					line.serviceId()));
		}
		insertPrice(meal);
	}


	/**
	 * Same amounts a new order gets: no delivery fee before the survey, and no
	 * holiday among these dates.
	 */
	private void insertPrice(Meal meal) {
		var dishAmount = jdbc
				.queryForObject("SELECT sum(standard_unit_price_snapshot) FROM meal_dishes WHERE meal_id = ?",
						BigDecimal.class, meal.id())
				.multiply(BigDecimal.valueOf(meal.servingTables()));
		var serviceAmount = jdbc.queryForObject(
				"SELECT coalesce(sum(quantity * unit_price_snapshot), 0) FROM meal_services WHERE meal_id = ?",
				BigDecimal.class, meal.id());
		var exact = dishAmount.add(serviceAmount);
		var total = exact.divide(MONEY_ROUNDING_UNIT, 0, RoundingMode.HALF_UP).multiply(MONEY_ROUNDING_UNIT);
		jdbc.update("""
				INSERT INTO meal_prices (id, version, meal_id, dish_amount, service_amount, delivery_fee,
				surcharge, tax_rate, tax_amount, rounding_difference, total)
				VALUES (?, 0, ?, ?, ?, 0, 0, 0, 0, ?, ?)
				""", derivedId("meal-price", meal.id(), meal.id()), meal.id(), dishAmount, serviceAmount,
				total.subtract(exact), total);
	}


	private int count(String sql, Object... args) {
		return jdbc.queryForObject(sql, Integer.class, args);
	}


	private static void requireNone(int conflicts) {
		if (conflicts != 0) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_SHOWCASE_CONFLICT);
		}
	}


	private static UUID derivedId(String type, UUID meal, UUID part) {
		return UUID.nameUUIDFromBytes(
				("mastercookvn:showcase-seed:v1:" + type + ":" + meal + ":" + part).getBytes(StandardCharsets.UTF_8));
	}
}
