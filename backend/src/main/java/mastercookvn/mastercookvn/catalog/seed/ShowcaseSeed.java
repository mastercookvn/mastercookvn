package mastercookvn.mastercookvn.catalog.seed;

import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedIds.id;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Builder;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Category;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedLoader.Cursor;

/**
 * Menu sets, a larger crew and new orders waiting to be handled, on top of the
 * catalog and operations datasets.
 */
public record ShowcaseSeed(OperationsSeed operations, List<MenuSet> menuSets, List<Order> orders) {
	private static final String RESOURCE = "showcase.json";

	private static final String VERSION = "showcase-v1";

	private static final int RECOMMENDED_DISH_COUNT = 6;

	private static final int MINIMUM_ADVANCE_DAYS = 3;

	private static final int MAXIMUM_ADVANCE_DAYS = 90;

	public record MenuSet(UUID id, String name, String description, List<UUID> dishIds) {
	}

	public record Customer(UUID id, String name, String phone, String contactAddress) {
	}

	@Builder
	public record Order(UUID id, String code, Customer customer, OffsetDateTime createdAt, String notes,
			List<Meal> meals) {
	}

	@Builder
	public record Meal(UUID id, String eventType, String address, OffsetDateTime startsAt, OffsetDateTime endsAt,
			int servingTables, int setupTables, UUID menuSetId, List<ServiceLine> services, String notes) {
	}

	public record ServiceLine(UUID serviceId, BigDecimal quantity) {
	}

	public String version() {
		return operations.version();
	}


	public String checksum() {
		return operations.checksum();
	}


	static ShowcaseSeed load(CatalogSeedLoader loader, ValidatedCatalogSeed catalog, OperationsSeed released) {
		byte[] bytes = loader.bytes(RESOURCE);
		Cursor root = CatalogSeedLoader.parse(RESOURCE, bytes);
		root.fields("version", "equipment", "staff", "services", "menuSets", "orders");
		var seed = new ShowcaseSeed(OperationsSeed.read(root, VERSION, CatalogSeedLoader.sha256(bytes)),
				root.list("menuSets", ShowcaseSeed::menuSet), root.list("orders", ShowcaseSeed::order));
		seed.validateOperations(released);
		seed.validateMenuSets(catalog);
		seed.validateOrders(released);
		return seed;
	}


	private static MenuSet menuSet(Cursor value) {
		value.fields("id", "name", "description", "dishKeys");
		return new MenuSet(OperationsSeed.uuid(value.child("id")), value.text("name"), value.text("description"),
				value.list("dishKeys", dish -> id("dish", dish.text())));
	}


	private static Order order(Cursor value) {
		value.fields("id", "code", "customer", "createdAt", "notes", "meals");
		var customer = value.child("customer");
		customer.fields("id", "name", "phone", "contactAddress");
		return Order.builder().id(OperationsSeed.uuid(value.child("id"))).code(value.text("code"))
				.customer(new Customer(OperationsSeed.uuid(customer.child("id")), customer.text("name"),
						customer.text("phone"), customer.text("contactAddress")))
				.createdAt(time(value.child("createdAt"))).notes(value.nullableText("notes"))
				.meals(value.list("meals", ShowcaseSeed::meal)).build();
	}


	private static Meal meal(Cursor value) {
		value.fields("id", "eventType", "address", "startsAt", "endsAt", "servingTables", "setupTables", "menuSetId",
				"services", "notes");
		return Meal.builder().id(OperationsSeed.uuid(value.child("id"))).eventType(value.text("eventType"))
				.address(value.text("address")).startsAt(time(value.child("startsAt")))
				.endsAt(time(value.child("endsAt"))).servingTables(value.integer("servingTables"))
				.setupTables(value.integer("setupTables")).menuSetId(OperationsSeed.uuid(value.child("menuSetId")))
				.services(value.list("services", ShowcaseSeed::serviceLine)).notes(value.nullableText("notes")).build();
	}


	private static ServiceLine serviceLine(Cursor value) {
		value.fields("serviceId", "quantity");
		return new ServiceLine(OperationsSeed.uuid(value.child("serviceId")), value.decimal("quantity"));
	}


	private static OffsetDateTime time(Cursor value) {
		try {
			return OffsetDateTime.parse(value.text());
		} catch (DateTimeParseException exception) {
			throw value.invalid("expected ISO-8601 date and time with offset");
		}
	}


	private void validateOperations(OperationsSeed released) {
		requireDistinct("equipment", Stream.of(released, operations).flatMap(seed -> seed.equipment().stream())
				.flatMap(item -> Stream.of(item.id(), CatalogSeedStore.canonical(item.name()))));
		requireDistinct("staff", Stream.of(released, operations).flatMap(seed -> seed.staff().stream())
				.flatMap(person -> Stream.of(person.id(), person.phone(), CatalogSeedStore.canonical(person.name()))));
		requireDistinct("services", Stream.of(released, operations).flatMap(seed -> seed.services().stream())
				.flatMap(service -> Stream.of(service.id(), CatalogSeedStore.canonical(service.name()))));
	}


	private void validateMenuSets(ValidatedCatalogSeed catalog) {
		requireDistinct("menuSets",
				menuSets.stream().flatMap(set -> Stream.of(set.id(), CatalogSeedStore.canonical(set.name()))));
		Set<String> activeCategories = catalog.categories().stream().filter(Category::active).map(Category::key)
				.collect(Collectors.toSet());
		Set<UUID> servable = catalog.dishes().stream()
				.filter(dish -> dish.available() && activeCategories.contains(dish.categoryKey()))
				.map(dish -> id("dish", dish.key())).collect(Collectors.toSet());
		for (var set : menuSets) {
			require(!set.name().isBlank() && !set.description().isBlank(), "menuSets text");
			require(set.dishIds().size() >= RECOMMENDED_DISH_COUNT && servable.containsAll(set.dishIds()),
					"menuSets dishes");
			requireDistinct("menuSets dishes", set.dishIds().stream());
		}
	}


	private void validateOrders(OperationsSeed released) {
		requireDistinct("orders", orders.stream().flatMap(
				order -> Stream.of(order.id(), order.code(), order.customer().id(), order.customer().phone())));
		requireDistinct("meals", orders.stream().flatMap(order -> order.meals().stream()).map(Meal::id));
		Set<UUID> sets = menuSets.stream().map(MenuSet::id).collect(Collectors.toSet());
		Set<UUID> services = Stream.of(released, operations).flatMap(seed -> seed.services().stream())
				.map(OperationsSeed.Service::id).collect(Collectors.toSet());
		for (var order : orders) {
			require(order.customer().phone().matches("0[0-9]{9}") && !order.customer().name().isBlank()
					&& !order.meals().isEmpty(), "orders customer");
			for (var meal : order.meals()) {
				var advance = Duration.between(order.createdAt(), meal.startsAt()).toDays();
				require(advance >= MINIMUM_ADVANCE_DAYS && advance <= MAXIMUM_ADVANCE_DAYS
						&& meal.endsAt().isAfter(meal.startsAt()), "meals schedule");
				require(meal.servingTables() >= 1 && meal.setupTables() >= 0
						&& meal.setupTables() <= meal.servingTables(), "meals tables");
				require(sets.contains(meal.menuSetId()), "meals menuSetId");
				require(meal.services().stream().allMatch(
						line -> services.contains(line.serviceId()) && line.quantity().signum() > 0), "meals services");
				requireDistinct("meals services", meal.services().stream().map(ServiceLine::serviceId));
			}
		}
	}


	private static void requireDistinct(String field, Stream<?> values) {
		var seen = new HashSet<Object>();
		require(values.allMatch(seen::add), field);
	}


	private static void require(boolean condition, String field) {
		if (!condition) {
			throw new InvalidCatalogSeedException(List.of(RESOURCE + " [$] " + field + ": invalid or duplicate"));
		}
	}
}
