package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Ingredient;
import mastercookvn.mastercookvn.catalog.seed.FoodCostSeed.*;
import mastercookvn.mastercookvn.inventory.PriceProposalBatchStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision;

final class FoodCostSeedValidator {
	private static final List<YearMonth> PERIOD_MONTHS = List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10),
			YearMonth.of(2026, 11));

	private static final YearMonth PROPOSAL_MONTH = YearMonth.of(2026, 12);

	private static final Set<UUID> ACCOUNTS = Set.of(UUID.fromString("5c80cb3a-9ff6-4382-b55e-86970b68d1b5"),
			UUID.fromString("4a923c71-b658-4e8d-9f20-167a8c3d502e"),
			UUID.fromString("8c1e3a56-27d4-4b90-a681-5ef932dc074b"),
			UUID.fromString("f62b190d-83a7-4c51-956e-0d742ab83916"),
			UUID.fromString("ab5078e2-419c-46d3-8f65-72c190eab834"),
			UUID.fromString("76ec493a-d125-48b0-a397-e85f612c904d"));

	private static final UUID CONSULTANT_ACCOUNT = UUID.fromString("8c1e3a56-27d4-4b90-a681-5ef932dc074b");

	private static final String COUNT_CONVENTION = "OMITTED_CATALOG_INGREDIENTS_ZERO";

	private static final Set<MealStatus> SERVED = EnumSet.of(MealStatus.AWAITING_COUNT, MealStatus.AWAITING_SETTLEMENT,
			MealStatus.COMPLETED);

	private static final List<BigDecimal> WEIGHTS = List.of(new BigDecimal("1.5"), new BigDecimal("1.5"),
			new BigDecimal("2"));

	private FoodCostSeedValidator() {
	}


	static Map<YearMonth, List<InventoryLine>> validate(String version, FoodCostSeed.Data data,
			ValidatedCatalogSeed catalog) {
		require("food-cost-v1".equals(version), "version", "expected food-cost-v1");
		require(COUNT_CONVENTION.equals(data.countConvention()), "countConvention",
				"expected OMITTED_CATALOG_INGREDIENTS_ZERO");
		Map<String, Ingredient> ingredients = catalog.ingredients().stream()
				.collect(Collectors.toMap(Ingredient::key, Function.identity()));
		validateCustomer(data.customer());
		Map<YearMonth, BigDecimal> revenue = validateOrders(data.orders(), data.customer());
		validatePurchases(data.purchases());
		validateSettings(data.settings());
		Map<YearMonth, List<InventoryLine>> inventory = validatePeriods(data, catalog, revenue);
		validateAcceptance(data.acceptance(), data.periods(), data.settings());
		validateProposal(data.proposal(), data.purchases(), ingredients);
		return inventory;
	}


	private static void validateCustomer(Customer customer) {
		require(customer.id() != null && nonblank(customer.name()) && customer.phone().matches("0[0-9]{9}"), "customer",
				"invalid identity");
		require(optionalText(customer.contactAddress()) && optionalText(customer.notes()), "customer", "invalid text");
	}


	private static Map<YearMonth, BigDecimal> validateOrders(List<Order> orders, Customer customer) {
		require(customer.id() != null && !orders.isEmpty(), "orders", "required");
		Set<UUID> orderIds = new HashSet<>();
		Set<String> orderCodes = new HashSet<>();
		Set<UUID> mealIds = new HashSet<>();
		Map<YearMonth, BigDecimal> revenue = new HashMap<>();
		for (Order order : orders) {
			require(orderIds.add(order.id()) && orderCodes.add(order.code()) && nonblank(order.code())
					&& order.customerId().equals(customer.id()) && account(order.createdById()), "order identity");
			require(order.channel() == OrderChannel.ON_BEHALF && order.createdById().equals(CONSULTANT_ACCOUNT)
					&& order.status() == OrderStatus.ACCEPTED && order.createdAt() != null, "order values");
			require(optionalText(order.notes()) && !order.meals().isEmpty(), "order content");
			for (Meal meal : order.meals()) {
				require(mealIds.add(meal.id()), "meal identity");
				validateMeal(meal);
				revenue.merge(YearMonth.from(meal.startsAt()), meal.price().dishAmount(), BigDecimal::add);
			}
		}
		return revenue;
	}


	private static void validateMeal(Meal meal) {
		require(meal.startsAt() != null && meal.endsAt() != null && meal.endsAt().isAfter(meal.startsAt())
				&& nonblank(meal.eventType()) && nonblank(meal.address()) && meal.servingTables() >= 1
				&& meal.setupTables() >= 0 && meal.setupTables() <= meal.servingTables() && meal.setupChairs() >= 0,
				"meal shape");
		require(SERVED.contains(meal.status()) && meal.statusUpdatedAt() != null && account(meal.statusUpdatedById())
				&& optionalText(meal.contactName()) && optionalPhone(meal.contactPhone()) && optionalText(meal.notes()),
				"meal status");
		Set<String> dishKeys = new HashSet<>();
		require(!meal.dishes().isEmpty() && meal.dishes().stream().allMatch(line -> dishKeys.add(line.dishKey())
				&& nonblank(line.dishName()) && positiveWhole(line.standardPrice())), "meal dishes");
		BigDecimal dishTotal = meal.dishes().stream().map(DishLine::standardPrice)
				.reduce(BigDecimal.ZERO, BigDecimal::add).multiply(BigDecimal.valueOf(meal.servingTables()));
		validatePrice(meal.price(), dishTotal);
	}


	private static void validatePrice(Price price, BigDecimal dishTotal) {
		require(price.dishAmount() != null && price.dishAmount().compareTo(dishTotal) == 0
				&& wholeAmount(price.serviceAmount()) && wholeAmount(price.deliveryFee())
				&& wholeAmount(price.surcharge()) && optionalText(price.surchargeReason())
				&& ratio(price.taxRate(), false) && wholeAmount(price.taxAmount())
				&& decimal(price.roundingDifference(), 48, 16, true) && wholeAmount(price.total()), "meal price shape");
		BigDecimal expectedTotal = price.dishAmount().add(price.serviceAmount()).add(price.deliveryFee())
				.add(price.surcharge()).add(price.taxAmount()).add(price.roundingDifference());
		require(expectedTotal.compareTo(price.total()) == 0, "meal price total");
	}


	private static void validatePurchases(List<Purchase> purchases) {
		require(!purchases.isEmpty(), "purchases", "required");
		Set<UUID> ids = new HashSet<>();
		Set<String> codes = new HashSet<>();
		Set<UUID> keys = new HashSet<>();
		DateTimeFormatter codeMonth = DateTimeFormatter.ofPattern("yyyyMM");
		for (Purchase purchase : purchases) {
			YearMonth month = YearMonth.from(purchase.enteredAt());
			String expectedPrefix = "PN-" + month.format(codeMonth) + "-";
			require(ids.add(purchase.id()) && codes.add(purchase.code()) && keys.add(purchase.idempotencyKey())
					&& PERIOD_MONTHS.contains(month) && purchase.code().matches("PN-[0-9]{6}-[0-9]{4}")
					&& purchase.code().startsWith(expectedPrefix), "purchase identity");
			require(purchase.enteredAt() != null && purchase.enteredAt().getOffset().equals(ZoneOffset.ofHours(7))
					&& nonblank(purchase.supplierName()) && optionalPhone(purchase.supplierPhone())
					&& optionalText(purchase.notes()) && account(purchase.enteredById()), "purchase details");
			Set<String> ingredientKeys = new HashSet<>();
			require(!purchase.lines().isEmpty(), "purchase lines");
			for (PurchaseLine line : purchase.lines()) {
				require(ingredientKeys.add(line.ingredientKey()) && positiveDecimal(line.quantity(), 24, 6, false)
						&& wholeAmount(line.unitPrice()) && nonblank(line.unitSnapshot()), "purchase line");
			}
		}
	}


	private static void validateSettings(Settings settings) {
		require(settings != null && settings.id() != null && settings.effectiveAt() != null
				&& settings.effectiveAt().getOffset().equals(ZoneOffset.ofHours(7)) && account(settings.updatedById()),
				"settings identity");
		require(ratio(settings.targetFoodCost(), true) && ratio(settings.taxRate(), false)
				&& settings.recommendedDishCount() > 0 && ratio(settings.defaultEquipmentReserveRate(), false)
				&& ratio(settings.maximumTableReductionRate(), false) && atMostOne(settings.maximumTableReductionRate())
				&& wholeAmount(settings.deliveryFeePerKm()) && decimal(settings.freeDeliveryRadiusKm(), 24, 6, true)
				&& decimal(settings.referenceRadiusKm(), 24, 6, true)
				&& ratio(settings.compensationExemptLossRate(), false) && positiveWhole(settings.moneyRoundingUnit())
				&& intRange(settings.maximumFailedLoginAttempts(), 1, Integer.MAX_VALUE)
				&& ratio(settings.holidaySurchargeRate(), false) && ratio(settings.tetSurchargeRate(), false),
				"settings values");
		require(ratio(settings.minimumDepositRate(), false) && ratio(settings.maximumDepositRate(), false)
				&& settings.minimumDepositRate().compareTo(new BigDecimal("0.5")) >= 0
				&& settings.maximumDepositRate().compareTo(BigDecimal.ONE) <= 0
				&& settings.minimumDepositRate().compareTo(settings.maximumDepositRate()) <= 0
				&& intRange(settings.quotationValidityDays(), 1, Integer.MAX_VALUE)
				&& intRange(settings.temporaryHoldHours(), 1, Integer.MAX_VALUE)
				&& intRange(settings.qrValidityMinutes(), 1, Integer.MAX_VALUE)
				&& intRange(settings.minimumAdvanceBookingDays(), 0, Integer.MAX_VALUE)
				&& intRange(settings.maximumAdvanceBookingDays(), 1, Integer.MAX_VALUE)
				&& settings.minimumAdvanceBookingDays() <= settings.maximumAdvanceBookingDays()
				&& intRange(settings.minimumServingTables(), 1, Integer.MAX_VALUE)
				&& intRange(settings.dishChangeDeadlineDays(), 0, Integer.MAX_VALUE)
				&& intRange(settings.tableChangeDeadlineDays(), 0, Integer.MAX_VALUE), "settings booking values");
		require(intRange(settings.staffArrivalBeforeHours(), 0, Integer.MAX_VALUE)
				&& intRange(settings.equipmentCleaningBufferHours(), 0, Integer.MAX_VALUE)
				&& intRange(settings.maximumWorkingHoursPerDay(), 1, Integer.MAX_VALUE)
				&& intRange(settings.minimumRestHoursBetweenShifts(), 0, Integer.MAX_VALUE)
				&& intRange(settings.setupTablesPerServer(), 1, Integer.MAX_VALUE)
				&& intRange(settings.servingTablesPerCook(), 1, Integer.MAX_VALUE)
				&& intRange(settings.minimumCooks(), 1, Integer.MAX_VALUE)
				&& intRange(settings.driversPerTenTables(), 0, Integer.MAX_VALUE), "settings operation values");
		validateTiers(settings.depositRefundTiers());
	}


	private static void validateTiers(List<RefundTier> tiers) {
		require(tiers != null && !tiers.isEmpty(), "refund tiers");
		Set<Integer> days = new HashSet<>();
		require(tiers.stream().allMatch(tier -> tier.minimumDays() >= 0 && days.add(tier.minimumDays())
				&& ratio(tier.refundRate(), false) && atMostOne(tier.refundRate())), "refund tiers values");
		require(days.contains(0), "refund tiers", "must cover day 0");
		List<RefundTier> sorted = tiers.stream().sorted(Comparator.comparingInt(RefundTier::minimumDays)).toList();
		BigDecimal previous = BigDecimal.ZERO;
		for (RefundTier tier : sorted) {
			require(tier.refundRate().compareTo(previous) >= 0, "refund tiers order");
			previous = tier.refundRate();
		}
	}


	private static Map<YearMonth, List<InventoryLine>> validatePeriods(FoodCostSeed.Data data,
			ValidatedCatalogSeed catalog, Map<YearMonth, BigDecimal> revenue) {
		List<Period> periods = data.periods();
		require(periods.size() == PERIOD_MONTHS.size(), "periods", "expected three closed periods");
		Set<UUID> ids = new HashSet<>();
		Set<UUID> closeKeys = new HashSet<>();
		for (int index = 0; index < periods.size(); index++) {
			Period period = periods.get(index);
			require(period.month().equals(PERIOD_MONTHS.get(index)) && ids.add(period.id())
					&& closeKeys.add(period.closeKey()), "period identity");
			require(period.countedAt() != null && period.closedAt() != null
					&& !period.closedAt().isBefore(period.countedAt()) && account(period.countedById())
					&& account(period.closedById()), "period audit");
			require(period.opening().isEmpty() == (index > 0) && (index > 0 || !period.opening().isEmpty()),
					"period opening");
			validatePeriodLines(period, catalog);
			require(wholeAmount(period.consumptionCost()) && wholeAmount(period.dishRevenue())
					&& wholeSignedWhole(period.ingredientProfit())
					&& (period.actualFoodCost() == null
							? ratio(BigDecimal.ONE, true)
							: ratio(period.actualFoodCost(), false)),
					"period summary shape");
		}
		require(revenue.keySet().stream().allMatch(PERIOD_MONTHS::contains), "meal revenue month");
		return computeInventory(data, catalog, revenue);
	}


	private static void validatePeriodLines(Period period, ValidatedCatalogSeed catalog) {
		Map<String, Ingredient> ingredients = catalog.ingredients().stream()
				.collect(Collectors.toMap(Ingredient::key, Function.identity()));
		Set<String> opening = new HashSet<>();
		Set<String> counts = new HashSet<>();
		for (OpeningLine line : period.opening()) {
			require(ingredients.containsKey(line.ingredientKey()) && opening.add(line.ingredientKey())
					&& positiveDecimal(line.quantity(), 24, 6, true) && wholeAmount(line.unitPrice()),
					"period opening line");
		}
		for (CountLine line : period.counts()) {
			require(ingredients.containsKey(line.ingredientKey()) && counts.add(line.ingredientKey())
					&& positiveDecimal(line.quantity(), 24, 6, true) && optionalText(line.notes()),
					"period count line");
		}
	}


	private static Map<YearMonth, List<InventoryLine>> computeInventory(FoodCostSeed.Data data,
			ValidatedCatalogSeed catalog, Map<YearMonth, BigDecimal> revenue) {
		Map<YearMonth, List<InventoryLine>> inventory = new LinkedHashMap<>();
		Map<String, Amount> previous = new HashMap<>();
		for (int index = 0; index < data.periods().size(); index++) {
			Period period = data.periods().get(index);
			Map<String, Amount> opening = index == 0 ? openingAmounts(period) : previous;
			Map<String, Amount> purchased = purchasedAmounts(data.purchases(), period.month());
			Map<String, CountLine> counts = period.counts().stream()
					.collect(Collectors.toMap(CountLine::ingredientKey, Function.identity()));
			Map<String, Amount> closing = new HashMap<>();
			var context = new LineContext(period, opening, purchased, counts, closing);
			List<InventoryLine> lines = new ArrayList<>();
			BigDecimal totalConsumption = BigDecimal.ZERO;
			for (Ingredient ingredient : catalog.ingredients()) {
				InventoryLine line = line(ingredient, context);
				lines.add(line);
				totalConsumption = totalConsumption.add(line.consumptionCost());
			}
			BigDecimal expectedRevenue = revenue.getOrDefault(period.month(), BigDecimal.ZERO);
			BigDecimal expectedActual = expectedRevenue.signum() == 0
					? null
					: totalConsumption.divide(expectedRevenue, 8, RoundingMode.HALF_UP);
			require(same(period.consumptionCost(), totalConsumption) && same(period.dishRevenue(), expectedRevenue)
					&& same(period.actualFoodCost(), expectedActual)
					&& same(period.ingredientProfit(), expectedRevenue.subtract(totalConsumption)),
					"period " + period.month(), "summary does not match source records");
			inventory.put(period.month(), lines);
			previous = closing;
		}
		return inventory;
	}


	private static InventoryLine line(Ingredient ingredient, LineContext context) {
		Amount start = context.opening().getOrDefault(ingredient.key(), Amount.NONE);
		Amount bought = context.purchased().getOrDefault(ingredient.key(), Amount.NONE);
		CountLine count = context.counts().get(ingredient.key());
		require(count != null || (start.quantity().signum() == 0 && start.value().signum() == 0
				&& bought.quantity().signum() == 0 && bought.value().signum() == 0),
				"period " + context.period().month(), "explicit count required for ingredient with activity");
		BigDecimal closingQuantity = count == null ? BigDecimal.ZERO : count.quantity();
		BigDecimal availableQuantity = start.quantity().add(bought.quantity());
		BigDecimal availableValue = start.value().add(bought.value());
		require(closingQuantity.signum() >= 0 && closingQuantity.compareTo(availableQuantity) <= 0,
				"period " + context.period().month(), "closing quantity exceeds available");
		BigDecimal average;
		BigDecimal closingValue;
		if (availableQuantity.signum() == 0) {
			average = BigDecimal.ZERO.setScale(6);
			closingValue = BigDecimal.ZERO;
		} else {
			average = availableValue.divide(availableQuantity, 6, RoundingMode.HALF_UP);
			closingValue = availableValue.multiply(closingQuantity).divide(availableQuantity, 0, RoundingMode.HALF_UP);
		}
		BigDecimal consumption = availableValue.subtract(closingValue);
		context.closing().put(ingredient.key(), new Amount(closingQuantity, closingValue));
		return InventoryLine.builder().ingredientId(CatalogSeedIds.id("ingredient", ingredient.key()))
				.ingredientKey(ingredient.key()).openingQuantity(start.quantity()).openingValue(start.value())
				.purchasedQuantity(bought.quantity()).purchasedValue(bought.value()).closingQuantity(closingQuantity)
				.averageUnitPrice(average).closingValue(closingValue).consumptionCost(consumption)
				.notes(count == null ? null : count.notes()).build();
	}


	private static Map<String, Amount> openingAmounts(Period period) {
		Map<String, Amount> amounts = new HashMap<>();
		for (OpeningLine line : period.opening()) {
			BigDecimal value = lineAmount(line.quantity(), line.unitPrice());
			amounts.put(line.ingredientKey(), new Amount(line.quantity(), value));
		}
		return amounts;
	}


	private static Map<String, Amount> purchasedAmounts(List<Purchase> purchases, YearMonth month) {
		Map<String, Amount> amounts = new HashMap<>();
		for (Purchase purchase : purchases) {
			if (!YearMonth.from(purchase.enteredAt()).equals(month)) {
				continue;
			}
			for (PurchaseLine line : purchase.lines()) {
				Amount amount = new Amount(line.quantity(), lineAmount(line.quantity(), line.unitPrice()));
				amounts.merge(line.ingredientKey(), amount, Amount::plus);
			}
		}
		return amounts;
	}


	private static void validateAcceptance(Acceptance acceptance, List<Period> periods, Settings settings) {
		require(acceptance != null && acceptance.id() != null && acceptance.requestKey() != null
				&& acceptance.sourcePeriodMonth().equals(YearMonth.of(2026, 10)) && account(acceptance.acceptedById()),
				"acceptance identity");
		Period period = periods.stream().filter(value -> value.month().equals(acceptance.sourcePeriodMonth()))
				.findFirst().orElseThrow(() -> invalid("acceptance", "source period missing"));
		require(period.closeKey().equals(acceptance.sourceCloseKey()) && period.actualFoodCost() != null
				&& period.actualFoodCost().signum() > 0 && same(acceptance.targetFoodCost(), period.actualFoodCost())
				&& same(settings.targetFoodCost(), acceptance.targetFoodCost()) && acceptance.effectiveAt() != null
				&& acceptance.effectiveAt().getOffset().equals(ZoneOffset.ofHours(7))
				&& acceptance.effectiveAt().toInstant().equals(settings.effectiveAt().toInstant())
				&& !acceptance.effectiveAt().isBefore(period.closedAt())
				&& acceptance.acceptedById().equals(settings.updatedById()), "acceptance provenance");
	}


	private static void validateProposal(Proposal proposal, List<Purchase> purchases, Map<String, Ingredient> catalog) {
		OffsetDateTime anchor = BusinessClock.startOf(PROPOSAL_MONTH);
		require(proposal != null && proposal.month().equals(PROPOSAL_MONTH)
				&& proposal.fromDate().equals(anchor.minusDays(30)) && proposal.toDate().equals(anchor)
				&& proposal.calculationAt().equals(anchor) && proposal.createdAt() != null
				&& !proposal.createdAt().isBefore(anchor) && proposal.source() != null, "proposal metadata");
		require(!proposal.lines().isEmpty(), "proposal lines");
		Map<String, BigDecimal> expected = weightedPrices(purchases, proposal.fromDate(), proposal.toDate());
		Set<UUID> ids = new HashSet<>();
		Set<String> keys = new HashSet<>();
		Set<UUID> decisionKeys = new HashSet<>();
		int processed = 0;
		for (ProposalLine line : proposal.lines()) {
			Ingredient ingredient = catalog.get(line.ingredientKey());
			require(ingredient != null && ids.add(line.id()) && keys.add(line.ingredientKey())
					&& same(line.previousPrice(), ingredient.currentPrice()) && wholeAmount(line.previousPrice())
					&& wholeAmount(line.proposedPrice())
					&& (line.selectedPrice() == null
							? line.status() == PriceDecision.SKIPPED || line.status() == null
							: wholeAmount(line.selectedPrice())),
					"proposal line price");
			require(expected.containsKey(line.ingredientKey())
					&& same(line.proposedPrice(), expected.get(line.ingredientKey())), "proposal line proposed price");
			processed += validateDecision(line, decisionKeys);
		}
		require(keys.equals(expected.keySet()), "proposal lines", "must include purchased ingredients only");
		PriceProposalBatchStatus expectedStatus = processed == proposal.lines().size()
				? PriceProposalBatchStatus.COMPLETED
				: PriceProposalBatchStatus.OPEN;
		require(proposal.status() == expectedStatus, "proposal status");
		require(proposal.lines().stream().anyMatch(line -> line.status() == PriceDecision.ACCEPTED)
				&& proposal.lines().stream().anyMatch(line -> line.status() == PriceDecision.ADJUSTED)
				&& proposal.lines().stream().anyMatch(line -> line.status() == PriceDecision.SKIPPED)
				&& proposal.lines().stream().anyMatch(line -> line.status() == null), "proposal decisions");
		require(proposal.lines().stream().anyMatch(line -> line.proposedPrice().compareTo(line.previousPrice()) < 0)
				&& proposal.lines().stream().anyMatch(line -> line.proposedPrice().compareTo(line.previousPrice()) > 0)
				&& proposal.lines().stream()
						.anyMatch(line -> line.proposedPrice().compareTo(line.previousPrice()) == 0),
				"proposal price directions");
	}


	private static int validateDecision(ProposalLine line, Set<UUID> decisionKeys) {
		if (line.status() == null) {
			require(line.processedById() == null && line.processedAt() == null && line.selectedPrice() == null
					&& line.decisionKey() == null, "pending proposal line");
			return 0;
		}
		require(account(line.processedById()) && line.processedAt() != null
				&& line.processedAt().getOffset().equals(ZoneOffset.ofHours(7)) && line.decisionKey() != null
				&& decisionKeys.add(line.decisionKey()), "proposal decision identity");
		switch (line.status()) {
			case ACCEPTED ->
				require(line.selectedPrice() != null && line.selectedPrice().compareTo(line.proposedPrice()) == 0,
						"accepted proposal line");
			case ADJUSTED ->
				require(line.selectedPrice() != null && line.selectedPrice().compareTo(line.proposedPrice()) != 0,
						"adjusted proposal line");
			case SKIPPED -> require(line.selectedPrice() == null, "skipped proposal line");
			default -> throw invalid("proposal decision", "unknown status");
		}
		return 1;
	}


	private static Map<String, BigDecimal> weightedPrices(List<Purchase> purchases, OffsetDateTime from,
			OffsetDateTime to) {
		Map<String, BigDecimal> value = new HashMap<>();
		Map<String, BigDecimal> quantity = new HashMap<>();
		for (Purchase purchase : purchases) {
			if (purchase.enteredAt().isBefore(from) || !purchase.enteredAt().isBefore(to)) {
				continue;
			}
			long interval = Duration.between(from, purchase.enteredAt()).toDays() / 10;
			BigDecimal weight = WEIGHTS.get((int) Math.clamp(interval, 0, WEIGHTS.size() - 1));
			for (PurchaseLine line : purchase.lines()) {
				BigDecimal weightedQuantity = line.quantity().multiply(weight);
				quantity.merge(line.ingredientKey(), weightedQuantity, BigDecimal::add);
				value.merge(line.ingredientKey(), weightedQuantity.multiply(line.unitPrice()), BigDecimal::add);
			}
		}
		Map<String, BigDecimal> result = new HashMap<>();
		for (String key : quantity.keySet()) {
			result.put(key, value.get(key).divide(quantity.get(key), 0, RoundingMode.HALF_UP));
		}
		return result;
	}


	private static BigDecimal lineAmount(BigDecimal quantity, BigDecimal unitPrice) {
		return quantity.multiply(unitPrice).setScale(0, RoundingMode.HALF_UP);
	}


	private static boolean account(UUID id) {
		return id != null && ACCOUNTS.contains(id);
	}


	private static boolean nonblank(String text) {
		return text != null && !text.isBlank() && text.indexOf('\0') < 0 && text.length() <= 255;
	}


	private static boolean optionalText(String text) {
		return text == null || (text.indexOf('\0') < 0 && text.length() <= 2000);
	}


	private static boolean optionalPhone(String phone) {
		return phone == null || phone.matches("0[0-9]{9}");
	}


	private static boolean positiveWhole(BigDecimal value) {
		return wholeAmount(value) && value.signum() > 0;
	}


	private static boolean wholeAmount(BigDecimal value) {
		return decimal(value, 24, 0, true);
	}


	private static boolean wholeSignedWhole(BigDecimal value) {
		if (value == null) {
			return false;
		}
		BigDecimal stripped = value.stripTrailingZeros();
		return stripped.scale() <= 0 && stripped.precision() - stripped.scale() <= 24;
	}


	private static boolean ratio(BigDecimal value, boolean positive) {
		return decimal(value, 18, 8, !positive);
	}


	private static boolean decimal(BigDecimal value, int precision, int scale, boolean nonNegative) {
		if (value == null || (nonNegative ? value.signum() < 0 : value.signum() <= 0)) {
			return false;
		}
		BigDecimal stripped = value.stripTrailingZeros();
		return stripped.scale() <= scale && (long) stripped.precision() - stripped.scale() <= precision - scale;
	}


	private static boolean positiveDecimal(BigDecimal value, int precision, int scale, boolean allowZero) {
		return decimal(value, precision, scale, allowZero);
	}


	private static boolean atMostOne(BigDecimal value) {
		return value != null && value.compareTo(BigDecimal.ONE) <= 0;
	}


	private static boolean intRange(int value, int minimum, int maximum) {
		return value >= minimum && value <= maximum;
	}


	private static boolean same(BigDecimal first, BigDecimal second) {
		return first == null ? second == null : second != null && first.compareTo(second) == 0;
	}


	private static void require(boolean condition, String field) {
		require(condition, field, "invalid or duplicate");
	}


	private static void require(boolean condition, String field, String detail) {
		if (!condition) {
			throw invalid(field, detail);
		}
	}


	private static InvalidCatalogSeedException invalid(String field, String detail) {
		return new InvalidCatalogSeedException(List.of("food-cost.json [$] " + field + ": " + detail));
	}


	private record Amount(BigDecimal quantity, BigDecimal value) {
		static final Amount NONE = new Amount(BigDecimal.ZERO, BigDecimal.ZERO);

		Amount plus(Amount other) {
			return new Amount(quantity.add(other.quantity()), value.add(other.value()));
		}
	}


	private record LineContext(Period period, Map<String, Amount> opening, Map<String, Amount> purchased,
			Map<String, CountLine> counts, Map<String, Amount> closing) {
	}
}
