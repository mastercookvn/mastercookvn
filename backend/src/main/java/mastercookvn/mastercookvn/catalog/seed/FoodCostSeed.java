package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.Builder;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Dish;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Ingredient;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedLoader.Cursor;
import mastercookvn.mastercookvn.inventory.PriceProposalBatchStatus;
import mastercookvn.mastercookvn.inventory.PriceProposalSource;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision;

public final class FoodCostSeed {
	private final String version;

	private final String checksum;

	private final Data data;

	private final Map<YearMonth, List<InventoryLine>> inventory;

	private FoodCostSeed(String version, String checksum, Data data, Map<YearMonth, List<InventoryLine>> inventory) {
		this.version = version;
		this.checksum = checksum;
		this.data = data;
		var copied = new LinkedHashMap<YearMonth, List<InventoryLine>>();
		inventory.forEach((month, lines) -> copied.put(month, List.copyOf(lines)));
		this.inventory = java.util.Collections.unmodifiableMap(copied);
	}


	public String version() {
		return version;
	}


	public String checksum() {
		return checksum;
	}


	public String countConvention() {
		return data.countConvention();
	}


	public Customer customer() {
		return data.customer();
	}


	public List<Order> orders() {
		return data.orders();
	}


	public List<Purchase> purchases() {
		return data.purchases();
	}


	public List<Period> periods() {
		return data.periods();
	}


	public Settings settings() {
		return data.settings();
	}


	public Acceptance acceptance() {
		return data.acceptance();
	}


	public Proposal proposal() {
		return data.proposal();
	}


	public List<InventoryLine> inventoryLines(YearMonth month) {
		return inventory.getOrDefault(month, List.of());
	}


	static FoodCostSeed load(CatalogSeedLoader loader, ValidatedCatalogSeed catalog) {
		byte[] bytes = loader.bytes("food-cost.json");
		Cursor root = CatalogSeedLoader.parse("food-cost.json", bytes);
		root.fields("version", "countConvention", "customer", "orders", "purchases", "periods", "settings",
				"acceptance", "proposal");
		Map<String, Ingredient> ingredients = catalog.ingredients().stream()
				.collect(Collectors.toMap(Ingredient::key, Function.identity()));
		Map<String, Dish> dishes = catalog.dishes().stream().collect(Collectors.toMap(Dish::key, Function.identity()));
		var customer = customer(root.child("customer"));
		var orders = root.list("orders", value -> order(value, dishes));
		var purchases = root.list("purchases", value -> purchase(value, ingredients));
		var periods = root.list("periods", value -> period(value, ingredients));
		var settings = settings(root.child("settings"));
		var acceptance = acceptance(root.child("acceptance"));
		var proposal = proposal(root.child("proposal"), ingredients);
		var data = new Data(root.text("countConvention"), customer, orders, purchases, periods, settings, acceptance,
				proposal);
		String version = root.text("version");
		var inventory = FoodCostSeedValidator.validate(version, data, catalog);
		return new FoodCostSeed(version, CatalogSeedLoader.sha256(bytes), data, inventory);
	}


	private static Customer customer(Cursor value) {
		value.fields("id", "name", "phone", "contactAddress", "notes");
		return new Customer(uuid(value.child("id")), value.text("name"), value.text("phone"),
				value.nullableText("contactAddress"), value.nullableText("notes"));
	}


	private static Order order(Cursor value, Map<String, Dish> dishes) {
		value.fields("id", "code", "customerId", "createdById", "channel", "status", "createdAt", "notes", "meals");
		return Order.builder().id(uuid(value.child("id"))).code(value.text("code"))
				.customerId(uuid(value.child("customerId"))).createdById(uuid(value.child("createdById")))
				.channel(enumeration(value.child("channel"), OrderChannel.class))
				.status(enumeration(value.child("status"), OrderStatus.class))
				.createdAt(timestamp(value.child("createdAt"))).notes(value.nullableText("notes"))
				.meals(value.list("meals", meal -> meal(meal, dishes))).build();
	}


	private static Meal meal(Cursor value, Map<String, Dish> dishes) {
		value.fields("id", "eventType", "address", "startsAt", "endsAt", "servingTables", "setupTables", "setupChairs",
				"contactName", "contactPhone", "status", "statusUpdatedById", "statusUpdatedAt", "notes", "dishes",
				"price");
		return Meal.builder().id(uuid(value.child("id"))).eventType(value.text("eventType"))
				.address(value.text("address")).startsAt(timestamp(value.child("startsAt")))
				.endsAt(timestamp(value.child("endsAt"))).servingTables(value.integer("servingTables"))
				.setupTables(value.integer("setupTables")).setupChairs(value.integer("setupChairs"))
				.contactName(value.nullableText("contactName")).contactPhone(value.nullableText("contactPhone"))
				.status(enumeration(value.child("status"), MealStatus.class))
				.statusUpdatedById(uuid(value.child("statusUpdatedById")))
				.statusUpdatedAt(timestamp(value.child("statusUpdatedAt"))).notes(value.nullableText("notes"))
				.dishes(value.list("dishes", line -> dishLine(line, dishes))).price(price(value.child("price")))
				.build();
	}


	private static DishLine dishLine(Cursor value, Map<String, Dish> dishes) {
		value.fields("dishKey");
		String key = value.text("dishKey");
		Dish dish = dishes.get(key);
		if (dish == null) {
			throw value.child("dishKey").invalid("unknown catalog dish");
		}
		return new DishLine(CatalogSeedIds.id("dish", key), key, dish.name(), dish.standardPrice());
	}


	private static Price price(Cursor value) {
		value.fields("dishAmount", "serviceAmount", "deliveryFee", "surcharge", "surchargeReason", "taxRate",
				"taxAmount", "roundingDifference", "total");
		return new Price(value.decimal("dishAmount"), value.decimal("serviceAmount"), value.decimal("deliveryFee"),
				value.decimal("surcharge"), value.nullableText("surchargeReason"), value.decimal("taxRate"),
				value.decimal("taxAmount"), value.decimal("roundingDifference"), value.decimal("total"));
	}


	private static Purchase purchase(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("id", "code", "enteredAt", "supplierName", "supplierPhone", "notes", "enteredById",
				"idempotencyKey", "lines");
		return Purchase.builder().id(uuid(value.child("id"))).code(value.text("code"))
				.enteredAt(timestamp(value.child("enteredAt"))).supplierName(value.text("supplierName"))
				.supplierPhone(value.nullableText("supplierPhone")).notes(value.nullableText("notes"))
				.enteredById(uuid(value.child("enteredById"))).idempotencyKey(uuid(value.child("idempotencyKey")))
				.lines(value.list("lines", line -> purchaseLine(line, ingredients))).build();
	}


	private static PurchaseLine purchaseLine(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("ingredientKey", "quantity", "unitPrice");
		Ingredient ingredient = ingredient(value, ingredients);
		return new PurchaseLine(CatalogSeedIds.id("ingredient", ingredient.key()), ingredient.key(),
				ingredient.standardUnit(), value.decimal("quantity"), value.decimal("unitPrice"));
	}


	private static Period period(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("id", "month", "closeKey", "countedById", "countedAt", "closedById", "closedAt", "opening",
				"counts", "dishRevenue", "consumptionCost", "actualFoodCost", "ingredientProfit");
		return Period.builder().id(uuid(value.child("id"))).month(month(value.child("month")))
				.closeKey(uuid(value.child("closeKey"))).countedById(uuid(value.child("countedById")))
				.countedAt(timestamp(value.child("countedAt"))).closedById(uuid(value.child("closedById")))
				.closedAt(timestamp(value.child("closedAt")))
				.opening(value.list("opening", line -> openingLine(line, ingredients)))
				.counts(value.list("counts", line -> countLine(line, ingredients)))
				.dishRevenue(value.decimal("dishRevenue")).consumptionCost(value.decimal("consumptionCost"))
				.actualFoodCost(nullableDecimal(value.child("actualFoodCost")))
				.ingredientProfit(value.decimal("ingredientProfit")).build();
	}


	private static OpeningLine openingLine(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("ingredientKey", "quantity", "unitPrice");
		Ingredient ingredient = ingredient(value, ingredients);
		return new OpeningLine(CatalogSeedIds.id("ingredient", ingredient.key()), ingredient.key(),
				value.decimal("quantity"), value.decimal("unitPrice"));
	}


	private static CountLine countLine(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("ingredientKey", "quantity", "notes");
		Ingredient ingredient = ingredient(value, ingredients);
		return new CountLine(CatalogSeedIds.id("ingredient", ingredient.key()), ingredient.key(),
				value.decimal("quantity"), value.nullableText("notes"));
	}


	private static Settings settings(Cursor value) {
		value.fields("id", "targetFoodCost", "taxRate", "recommendedDishCount", "minimumDepositRate",
				"maximumDepositRate", "defaultEquipmentReserveRate", "quotationValidityDays", "temporaryHoldHours",
				"qrValidityMinutes", "minimumAdvanceBookingDays", "maximumAdvanceBookingDays", "minimumServingTables",
				"dishChangeDeadlineDays", "tableChangeDeadlineDays", "maximumTableReductionRate",
				"freeDeliveryRadiusKm", "deliveryFeePerKm", "referenceRadiusKm", "staffArrivalBeforeHours",
				"equipmentCleaningBufferHours", "maximumWorkingHoursPerDay", "minimumRestHoursBetweenShifts",
				"setupTablesPerServer", "servingTablesPerCook", "minimumCooks", "driversPerTenTables",
				"compensationExemptLossRate", "moneyRoundingUnit", "maximumFailedLoginAttempts", "holidaySurchargeRate",
				"tetSurchargeRate", "effectiveAt", "updatedById", "depositRefundTiers");
		return Settings.builder().id(uuid(value.child("id"))).targetFoodCost(value.decimal("targetFoodCost"))
				.taxRate(value.decimal("taxRate")).recommendedDishCount(value.integer("recommendedDishCount"))
				.minimumDepositRate(value.decimal("minimumDepositRate"))
				.maximumDepositRate(value.decimal("maximumDepositRate"))
				.defaultEquipmentReserveRate(value.decimal("defaultEquipmentReserveRate"))
				.quotationValidityDays(value.integer("quotationValidityDays"))
				.temporaryHoldHours(value.integer("temporaryHoldHours"))
				.qrValidityMinutes(value.integer("qrValidityMinutes"))
				.minimumAdvanceBookingDays(value.integer("minimumAdvanceBookingDays"))
				.maximumAdvanceBookingDays(value.integer("maximumAdvanceBookingDays"))
				.minimumServingTables(value.integer("minimumServingTables"))
				.dishChangeDeadlineDays(value.integer("dishChangeDeadlineDays"))
				.tableChangeDeadlineDays(value.integer("tableChangeDeadlineDays"))
				.maximumTableReductionRate(value.decimal("maximumTableReductionRate"))
				.freeDeliveryRadiusKm(value.decimal("freeDeliveryRadiusKm"))
				.deliveryFeePerKm(value.decimal("deliveryFeePerKm"))
				.referenceRadiusKm(value.decimal("referenceRadiusKm"))
				.staffArrivalBeforeHours(value.integer("staffArrivalBeforeHours"))
				.equipmentCleaningBufferHours(value.integer("equipmentCleaningBufferHours"))
				.maximumWorkingHoursPerDay(value.integer("maximumWorkingHoursPerDay"))
				.minimumRestHoursBetweenShifts(value.integer("minimumRestHoursBetweenShifts"))
				.setupTablesPerServer(value.integer("setupTablesPerServer"))
				.servingTablesPerCook(value.integer("servingTablesPerCook")).minimumCooks(value.integer("minimumCooks"))
				.driversPerTenTables(value.integer("driversPerTenTables"))
				.compensationExemptLossRate(value.decimal("compensationExemptLossRate"))
				.moneyRoundingUnit(value.decimal("moneyRoundingUnit"))
				.maximumFailedLoginAttempts(value.integer("maximumFailedLoginAttempts"))
				.holidaySurchargeRate(value.decimal("holidaySurchargeRate"))
				.tetSurchargeRate(value.decimal("tetSurchargeRate")).effectiveAt(timestamp(value.child("effectiveAt")))
				.updatedById(uuid(value.child("updatedById")))
				.depositRefundTiers(value.list("depositRefundTiers", FoodCostSeed::refundTier)).build();
	}


	private static RefundTier refundTier(Cursor value) {
		value.fields("minimumDays", "refundRate");
		return new RefundTier(value.integer("minimumDays"), value.decimal("refundRate"));
	}


	private static Acceptance acceptance(Cursor value) {
		value.fields("id", "sourcePeriodMonth", "sourceCloseKey", "targetFoodCost", "effectiveAt", "acceptedById",
				"requestKey");
		return Acceptance.builder().id(uuid(value.child("id")))
				.sourcePeriodMonth(month(value.child("sourcePeriodMonth")))
				.sourceCloseKey(uuid(value.child("sourceCloseKey"))).targetFoodCost(value.decimal("targetFoodCost"))
				.effectiveAt(timestamp(value.child("effectiveAt"))).acceptedById(uuid(value.child("acceptedById")))
				.requestKey(uuid(value.child("requestKey"))).build();
	}


	private static Proposal proposal(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("id", "month", "calculationAt", "fromDate", "toDate", "createdAt", "source", "status", "lines");
		return Proposal.builder().id(uuid(value.child("id"))).month(month(value.child("month")))
				.calculationAt(timestamp(value.child("calculationAt"))).fromDate(timestamp(value.child("fromDate")))
				.toDate(timestamp(value.child("toDate"))).createdAt(timestamp(value.child("createdAt")))
				.source(enumeration(value.child("source"), PriceProposalSource.class))
				.status(enumeration(value.child("status"), PriceProposalBatchStatus.class))
				.lines(value.list("lines", line -> proposalLine(line, ingredients))).build();
	}


	private static ProposalLine proposalLine(Cursor value, Map<String, Ingredient> ingredients) {
		value.fields("id", "ingredientKey", "previousPrice", "proposedPrice", "selectedPrice", "status",
				"processedById", "processedAt", "decisionKey");
		Ingredient ingredient = ingredient(value, ingredients);
		return ProposalLine.builder().id(uuid(value.child("id")))
				.ingredientId(CatalogSeedIds.id("ingredient", ingredient.key())).ingredientKey(ingredient.key())
				.previousPrice(value.decimal("previousPrice")).proposedPrice(value.decimal("proposedPrice"))
				.selectedPrice(nullableDecimal(value.child("selectedPrice")))
				.status(nullableEnumeration(value.child("status"), PriceDecision.class))
				.processedById(nullableUuid(value.child("processedById")))
				.processedAt(nullableTimestamp(value.child("processedAt")))
				.decisionKey(nullableUuid(value.child("decisionKey"))).build();
	}


	private static Ingredient ingredient(Cursor value, Map<String, Ingredient> ingredients) {
		String key = value.text("ingredientKey");
		Ingredient ingredient = ingredients.get(key);
		if (ingredient == null) {
			throw value.child("ingredientKey").invalid("unknown catalog ingredient");
		}
		return ingredient;
	}


	private static UUID uuid(Cursor value) {
		try {
			String text = value.text();
			UUID id = UUID.fromString(text);
			if (!id.toString().equals(text)) {
				throw value.invalid("expected canonical UUID");
			}
			return id;
		} catch (IllegalArgumentException exception) {
			throw value.invalid("expected canonical UUID");
		}
	}


	private static UUID nullableUuid(Cursor value) {
		return value.node().isNull() ? null : uuid(value);
	}


	private static OffsetDateTime timestamp(Cursor value) {
		try {
			return OffsetDateTime.parse(value.text());
		} catch (DateTimeParseException exception) {
			throw value.invalid("expected ISO offset timestamp");
		}
	}


	private static OffsetDateTime nullableTimestamp(Cursor value) {
		return value.node().isNull() ? null : timestamp(value);
	}


	private static YearMonth month(Cursor value) {
		try {
			return YearMonth.parse(value.text());
		} catch (DateTimeParseException exception) {
			throw value.invalid("expected YYYY-MM month");
		}
	}


	private static BigDecimal nullableDecimal(Cursor value) {
		return value.node().isNull() ? null : value.decimal();
	}


	private static <E extends Enum<E>> E enumeration(Cursor value, Class<E> type) {
		try {
			return Enum.valueOf(type, value.text());
		} catch (IllegalArgumentException exception) {
			throw value.invalid("unknown enum value");
		}
	}


	private static <E extends Enum<E>> E nullableEnumeration(Cursor value, Class<E> type) {
		return value.node().isNull() ? null : enumeration(value, type);
	}


	record Data(String countConvention, Customer customer, List<Order> orders, List<Purchase> purchases,
			List<Period> periods, Settings settings, Acceptance acceptance, Proposal proposal) {
		Data {
			orders = List.copyOf(orders);
			purchases = List.copyOf(purchases);
			periods = List.copyOf(periods);
		}
	}


	public record Customer(UUID id, String name, String phone, String contactAddress, String notes) {
	}


	@Builder
	public record Order(UUID id, String code, UUID customerId, UUID createdById, OrderChannel channel,
			OrderStatus status, OffsetDateTime createdAt, String notes, List<Meal> meals) {
		public Order {
			meals = List.copyOf(meals);
		}
	}


	@Builder
	public record Meal(UUID id, String eventType, String address, OffsetDateTime startsAt, OffsetDateTime endsAt,
			int servingTables, int setupTables, int setupChairs, String contactName, String contactPhone,
			MealStatus status, UUID statusUpdatedById, OffsetDateTime statusUpdatedAt, String notes,
			List<DishLine> dishes, Price price) {
		public Meal {
			dishes = List.copyOf(dishes);
		}
	}


	public record DishLine(UUID dishId, String dishKey, String dishName, BigDecimal standardPrice) {
	}


	public record Price(BigDecimal dishAmount, BigDecimal serviceAmount, BigDecimal deliveryFee, BigDecimal surcharge,
			String surchargeReason, BigDecimal taxRate, BigDecimal taxAmount, BigDecimal roundingDifference,
			BigDecimal total) {
	}


	@Builder
	public record Purchase(UUID id, String code, OffsetDateTime enteredAt, String supplierName, String supplierPhone,
			String notes, UUID enteredById, UUID idempotencyKey, List<PurchaseLine> lines) {
		public Purchase {
			lines = List.copyOf(lines);
		}
	}


	public record PurchaseLine(UUID ingredientId, String ingredientKey, String unitSnapshot, BigDecimal quantity,
			BigDecimal unitPrice) {
	}


	@Builder
	public record Period(UUID id, YearMonth month, UUID closeKey, UUID countedById, OffsetDateTime countedAt,
			UUID closedById, OffsetDateTime closedAt, List<OpeningLine> opening, List<CountLine> counts,
			BigDecimal dishRevenue, BigDecimal consumptionCost, BigDecimal actualFoodCost,
			BigDecimal ingredientProfit) {
		public Period {
			opening = List.copyOf(opening);
			counts = List.copyOf(counts);
		}
	}


	public record OpeningLine(UUID ingredientId, String ingredientKey, BigDecimal quantity, BigDecimal unitPrice) {
	}


	public record CountLine(UUID ingredientId, String ingredientKey, BigDecimal quantity, String notes) {
	}


	@Builder
	public record InventoryLine(UUID ingredientId, String ingredientKey, BigDecimal openingQuantity,
			BigDecimal openingValue, BigDecimal purchasedQuantity, BigDecimal purchasedValue,
			BigDecimal closingQuantity, BigDecimal averageUnitPrice, BigDecimal closingValue,
			BigDecimal consumptionCost, String notes) {
	}


	@Builder
	public record Settings(UUID id, BigDecimal targetFoodCost, BigDecimal taxRate, int recommendedDishCount,
			BigDecimal minimumDepositRate, BigDecimal maximumDepositRate, BigDecimal defaultEquipmentReserveRate,
			int quotationValidityDays, int temporaryHoldHours, int qrValidityMinutes, int minimumAdvanceBookingDays,
			int maximumAdvanceBookingDays, int minimumServingTables, int dishChangeDeadlineDays,
			int tableChangeDeadlineDays, BigDecimal maximumTableReductionRate, BigDecimal freeDeliveryRadiusKm,
			BigDecimal deliveryFeePerKm, BigDecimal referenceRadiusKm, int staffArrivalBeforeHours,
			int equipmentCleaningBufferHours, int maximumWorkingHoursPerDay, int minimumRestHoursBetweenShifts,
			int setupTablesPerServer, int servingTablesPerCook, int minimumCooks, int driversPerTenTables,
			BigDecimal compensationExemptLossRate, BigDecimal moneyRoundingUnit, int maximumFailedLoginAttempts,
			BigDecimal holidaySurchargeRate, BigDecimal tetSurchargeRate, OffsetDateTime effectiveAt, UUID updatedById,
			List<RefundTier> depositRefundTiers) {
		public Settings {
			depositRefundTiers = List.copyOf(depositRefundTiers);
		}
	}


	public record RefundTier(int minimumDays, BigDecimal refundRate) {
	}


	@Builder
	public record Acceptance(UUID id, YearMonth sourcePeriodMonth, UUID sourceCloseKey, BigDecimal targetFoodCost,
			OffsetDateTime effectiveAt, UUID acceptedById, UUID requestKey) {
	}


	@Builder
	public record Proposal(UUID id, YearMonth month, OffsetDateTime calculationAt, OffsetDateTime fromDate,
			OffsetDateTime toDate, OffsetDateTime createdAt, PriceProposalSource source,
			PriceProposalBatchStatus status, List<ProposalLine> lines) {
		public Proposal {
			lines = List.copyOf(lines);
		}
	}


	@Builder
	public record ProposalLine(UUID id, UUID ingredientId, String ingredientKey, BigDecimal previousPrice,
			BigDecimal proposedPrice, BigDecimal selectedPrice, PriceDecision status, UUID processedById,
			OffsetDateTime processedAt, UUID decisionKey) {
	}
}
