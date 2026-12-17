package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.application.BusinessClock.startOf;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.IngredientNotFoundException;
import mastercookvn.mastercookvn.catalog.IngredientRepository;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryPeriodView;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * The stock picture of one month shared by counting and closing: opening stock
 * from the previous closed month (or the first period's entered stock),
 * purchases summed live from purchase records, and the stored count lines.
 */
@Component
@Profile("!api-review")
public class InventoryLedger {
	private final InventoryPeriodRepository periodRepository;

	private final InventoryLineRepository lineRepository;

	private final IngredientPurchaseLineRepository purchaseLineRepository;

	private final IngredientRepository ingredientRepository;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public InventoryLedger(InventoryPeriodRepository periodRepository, InventoryLineRepository lineRepository,
			IngredientPurchaseLineRepository purchaseLineRepository, IngredientRepository ingredientRepository) {
		this.periodRepository = periodRepository;
		this.lineRepository = lineRepository;
		this.purchaseLineRepository = purchaseLineRepository;
		this.ingredientRepository = ingredientRepository;
	}


	record Amount(BigDecimal quantity, BigDecimal value) {
		static final Amount NONE = new Amount(BigDecimal.ZERO, BigDecimal.ZERO);

		Amount plus(Amount other) {
			return new Amount(quantity.add(other.quantity()), value.add(other.value()));
		}
	}


	/**
	 * One ingredient of the month. Opening values are null while the previous month
	 * is not closed.
	 */
	record Row(Ingredient ingredient, BigDecimal openingQuantity, BigDecimal openingValue, BigDecimal purchasedQuantity,
			BigDecimal purchasedValue, InventoryLine stored) {
	}


	record Snapshot(boolean openingKnown, List<Row> rows) {
	}


	/**
	 * Locks the month's period, creating a draft row first if this is the month's
	 * first writer.
	 */
	InventoryPeriod lockOrCreate(YearMonth month) {
		periodRepository.insertDraftIfAbsent(UUID.randomUUID(), month.atDay(1));
		return periodRepository.findByMonthForUpdate(month).orElseThrow(IllegalStateException::new);
	}


	boolean isFirstPeriod(YearMonth month) {
		return !periodRepository.existsByMonthLessThan(month);
	}


	Snapshot snapshot(YearMonth month, InventoryPeriod period) {
		return snapshot(month, period, Set.of());
	}


	/**
	 * Lists active ingredients plus any with stock, purchases, a stored line, or
	 * listed in {@code extra}.
	 */
	Snapshot snapshot(YearMonth month, InventoryPeriod period, Collection<UUID> extra) {
		Map<UUID, InventoryLine> stored = period == null ? Map.of() : storedLines(period);
		Optional<Map<UUID, Amount>> opening = opening(month, stored);
		Map<UUID, Amount> purchased = purchasedByIngredient(month);
		Set<UUID> ids = new HashSet<>(extra);
		ids.addAll(stored.keySet());
		ids.addAll(purchased.keySet());
		opening.ifPresent(stock -> stock.forEach((id, amount) -> {
			if (amount.quantity().signum() > 0) {
				ids.add(id);
			}
		}));
		List<Ingredient> ingredients = ids.isEmpty()
				? ingredientRepository.findByActiveTrue()
				: ingredientRepository.findByActiveTrueOrIdIn(ids);
		if (!ingredients.stream().map(Ingredient::getId).collect(Collectors.toSet()).containsAll(extra)) {
			throw new IngredientNotFoundException();
		}
		List<Row> rows = ingredients.stream().sorted(Comparator.comparing(Ingredient::getName)).map(ingredient -> {
			Amount start = opening.map(stock -> stock.getOrDefault(ingredient.getId(), Amount.NONE)).orElse(null);
			Amount bought = purchased.getOrDefault(ingredient.getId(), Amount.NONE);
			return new Row(ingredient, start == null ? null : start.quantity(), start == null ? null : start.value(),
					bought.quantity(), bought.value(), stored.get(ingredient.getId()));
		}).toList();
		return new Snapshot(opening.isPresent(), rows);
	}


	Map<UUID, Amount> purchasedByIngredient(YearMonth month) {
		Map<UUID, Amount> totals = new HashMap<>();
		for (IngredientPurchaseLine line : purchaseLineRepository.findEnteredBetween(startOf(month),
				startOf(month.plusMonths(1)))) {
			Amount amount = new Amount(line.getQuantity(),
					InventoryValuation.lineAmount(line.getQuantity(), line.getUnitPrice()));
			totals.merge(line.getIngredient().getId(), amount, Amount::plus);
		}
		return totals;
	}


	Map<UUID, InventoryLine> storedLines(InventoryPeriod period) {
		return lineRepository.findWithIngredientByPeriodId(period.getId()).stream().collect(Collectors
				.toMap(line -> line.getIngredient().getId(), Function.identity(), (a, b) -> a, LinkedHashMap::new));
	}


	InventoryLine save(InventoryLine line) {
		return lineRepository.save(line);
	}


	static InventoryLine newLine(InventoryPeriod period, Ingredient ingredient) {
		InventoryLine line = new InventoryLine();
		line.setPeriod(period);
		line.setIngredient(ingredient);
		line.setOpeningQuantity(BigDecimal.ZERO);
		line.setOpeningValue(BigDecimal.ZERO);
		line.setPurchasedQuantity(BigDecimal.ZERO);
		line.setPurchasedValue(BigDecimal.ZERO);
		return line;
	}


	static void applyTotals(InventoryLine line, Row row) {
		line.setOpeningQuantity(row.openingQuantity());
		line.setOpeningValue(row.openingValue());
		line.setPurchasedQuantity(row.purchasedQuantity());
		line.setPurchasedValue(row.purchasedValue());
	}


	static void requireWithinAvailable(Ingredient ingredient, BigDecimal counted, BigDecimal opening,
			BigDecimal purchased) {
		if (counted != null && opening != null && counted.compareTo(opening.add(purchased)) > 0) {
			throw new ClosingQuantityExceedsAvailableException(ingredient.getName());
		}
	}


	static ApiTypes.InventoryPeriodStatus toApiStatus(InventoryPeriodStatus status) {
		return status == null ? null : ApiTypes.InventoryPeriodStatus.valueOf(status.name());
	}


	static InventoryPeriodView toView(InventoryPeriod period) {
		return new InventoryPeriodView(period.getId(), period.getMonth(), toApiStatus(period.getStatus()),
				period.getStatus() != null, period.getDishRevenue(), period.getConsumptionCost(),
				period.getActualFoodCost(), period.getIngredientProfit(), idOf(period.getCountedBy()),
				period.getCountedAt(), idOf(period.getClosedBy()), period.getClosedAt());
	}


	private Optional<Map<UUID, Amount>> opening(YearMonth month, Map<UUID, InventoryLine> stored) {
		if (isFirstPeriod(month)) {
			Map<UUID, Amount> entered = new HashMap<>();
			stored.forEach(
					(id, line) -> entered.put(id, new Amount(line.getOpeningQuantity(), line.getOpeningValue())));
			return Optional.of(entered);
		}
		return periodRepository.findByMonth(month.minusMonths(1))
				.filter(previous -> previous.getStatus() == InventoryPeriodStatus.CLOSED)
				.map(previous -> lineRepository.findWithIngredientByPeriodId(previous.getId()).stream()
						.collect(Collectors.toMap(line -> line.getIngredient().getId(),
								line -> new Amount(line.getActualClosingQuantity(), line.getClosingValue()))));
	}


	private static UUID idOf(Account account) {
		return account == null ? null : account.getId();
	}
}
