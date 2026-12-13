package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.inventory.InventoryLedger.toApiStatus;
import static mastercookvn.mastercookvn.inventory.InventoryLedger.toView;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.IngredientNotFoundException;
import mastercookvn.mastercookvn.catalog.IngredientRepository;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryCountInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryCountLine;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryLineView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryPeriodView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.OpeningInventoryInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.OpeningInventoryLine;
import mastercookvn.mastercookvn.inventory.InventoryDtos.TargetFoodCostSuggestionView;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Amount;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Row;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Snapshot;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.settings.PricingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Monthly inventory periods up to submission of the count: opening stock, counting and the read views. */
@Service
@Profile("!api-review")
public class InventoryPeriodService {
	private static final Set<String> PERIOD_SORT_FIELDS = Set.of("month");

	private static final Sort.Order MONTH_DESC = Sort.Order.desc("month");

	private static final String INGREDIENT_NAME = "ingredientName";

	private final InventoryLedger ledger;

	private final InventoryPeriodRepository periodRepository;

	private final IngredientRepository ingredientRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	private final PricingSettings pricingSettings;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public InventoryPeriodService(InventoryLedger ledger, InventoryPeriodRepository periodRepository,
			IngredientRepository ingredientRepository, InventoryActors actors, BusinessClock clock,
			PricingSettings pricingSettings) {
		this.ledger = ledger;
		this.periodRepository = periodRepository;
		this.ingredientRepository = ingredientRepository;
		this.actors = actors;
		this.clock = clock;
		this.pricingSettings = pricingSettings;
	}


	@Transactional(readOnly = true)
	public PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth,
			ApiTypes.InventoryPeriodStatus status, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, MONTH_DESC, PERIOD_SORT_FIELDS);
		InventoryPeriodStatus domainStatus = status == null ? null : InventoryPeriodStatus.valueOf(status.name());
		return PageQueries.toResponse(periodRepository.search(parseMonth(fromMonth), parseMonth(toMonth),
				domainStatus, pageable), InventoryLedger::toView);
	}


	@Transactional(readOnly = true)
	public InventoryPeriodView period(String month) {
		return toView(periodRepository.findByMonth(YearMonth.parse(month))
				.orElseThrow(InventoryPeriodNotFoundException::new));
	}


	@Transactional(readOnly = true)
	public PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
		YearMonth period = YearMonth.parse(month);
		Optional<InventoryPeriod> stored = periodRepository.findByMonth(period);
		Snapshot snapshot = ledger.snapshot(period, stored.orElse(null));
		boolean closed = stored.map(p -> p.getStatus() == InventoryPeriodStatus.CLOSED).orElse(false);
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc(INGREDIENT_NAME), Set.of(INGREDIENT_NAME));
		Comparator<Row> byName = Comparator.comparing(row -> row.ingredient().getName());
		Sort.Order order = pageable.getSort().getOrderFor(INGREDIENT_NAME);
		if (order != null && order.isDescending()) {
			byName = byName.reversed();
		}
		List<InventoryLineView> rows = snapshot.rows().stream()
				.sorted(byName.thenComparing(row -> row.ingredient().getId()))
				.map(row -> toLineView(row, closed)).toList();
		int from = (int) Math.min(pageable.getOffset(), rows.size());
		int to = Math.min(from + pageable.getPageSize(), rows.size());
		return PageQueries.toResponse(new PageImpl<>(rows.subList(from, to), pageable, rows.size()),
				Function.identity());
	}


	@Transactional
	public InventoryPeriodView opening(String month, OpeningInventoryInput request) {
		YearMonth target = YearMonth.parse(month);
		InventoryPeriod period = ledger.lockOrCreate(target);
		requireNotClosed(period);
		if (!ledger.isFirstPeriod(target)) {
			throw new OpeningStockNotAllowedException();
		}
		Map<UUID, OpeningInventoryLine> submitted = uniqueByIngredient(request.lines(),
				OpeningInventoryLine::ingredientId);
		Map<UUID, Ingredient> ingredients = findIngredients(submitted.keySet());
		Map<UUID, InventoryLine> stored = ledger.storedLines(period);
		Map<UUID, Amount> purchased = ledger.purchasedByIngredient(target);
		for (OpeningInventoryLine input : submitted.values()) {
			Ingredient ingredient = ingredients.get(input.ingredientId());
			Amount bought = purchased.getOrDefault(ingredient.getId(), Amount.NONE);
			InventoryLine line = stored.computeIfAbsent(ingredient.getId(),
					id -> InventoryLedger.newLine(period, ingredient));
			line.setOpeningQuantity(input.quantity());
			line.setOpeningValue(InventoryValuation.lineAmount(input.quantity(), input.unitPrice()));
			line.setPurchasedQuantity(bought.quantity());
			line.setPurchasedValue(bought.value());
			InventoryLedger.requireWithinAvailable(ingredient, line.getActualClosingQuantity(), input.quantity(),
					bought.quantity());
			ledger.save(line);
		}
		returnToDraft(period);
		return toView(period);
	}


	@Transactional
	public InventoryPeriodView count(String month, InventoryCountInput request) {
		YearMonth target = YearMonth.parse(month);
		InventoryPeriod period = ledger.lockOrCreate(target);
		requireNotClosed(period);
		Map<UUID, InventoryCountLine> submitted = uniqueByIngredient(request.lines(),
				InventoryCountLine::ingredientId);
		Snapshot snapshot = ledger.snapshot(target, period, submitted.keySet());
		if (!snapshot.openingKnown()) {
			throw new PreviousInventoryPeriodNotClosedException();
		}
		boolean complete = saveCounts(period, snapshot, submitted);
		if (!Boolean.TRUE.equals(request.submit())) {
			period.setStatus(null);
			return toView(period);
		}
		if (!complete) {
			throw new InventoryCountIncompleteException();
		}
		period.setStatus(InventoryPeriodStatus.AWAITING_CLOSE);
		period.setCountedBy(actors.current());
		period.setCountedAt(clock.now());
		return toView(period);
	}


	@Transactional(readOnly = true)
	public TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		YearMonth source = YearMonth.parse(month);
		Optional<InventoryPeriod> period = periodRepository.findByMonth(source);
		InventoryPeriodStatus status = period.map(InventoryPeriod::getStatus).orElse(null);
		BigDecimal actual = period.map(InventoryPeriod::getActualFoodCost).orElse(null);
		boolean usable = status == InventoryPeriodStatus.CLOSED && actual != null && actual.signum() > 0;
		return new TargetFoodCostSuggestionView(source, source.plusMonths(1), toApiStatus(status),
				pricingSettings.current().targetFoodCost(), usable ? actual : null);
	}


	/**
	 * Called inside the caller's transaction before a purchase in {@code month} is recorded or changed. Closed
	 * periods refuse the change; a submitted count returns to draft because its purchase totals changed.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void lockForPurchaseChange(YearMonth month) {
		InventoryPeriod period = ledger.lockOrCreate(month);
		requireNotClosed(period);
		returnToDraft(period);
	}


	/** Saves every listed ingredient's line with current totals; returns whether all of them are counted. */
	private boolean saveCounts(InventoryPeriod period, Snapshot snapshot, Map<UUID, InventoryCountLine> submitted) {
		boolean complete = true;
		for (Row row : snapshot.rows()) {
			InventoryCountLine input = submitted.get(row.ingredient().getId());
			InventoryLine line = row.stored() == null ? InventoryLedger.newLine(period, row.ingredient()) : row.stored();
			BigDecimal counted = input == null ? line.getActualClosingQuantity() : input.actualClosingQuantity();
			InventoryLedger.requireWithinAvailable(row.ingredient(), counted, row.openingQuantity(),
					row.purchasedQuantity());
			InventoryLedger.applyTotals(line, row);
			line.setActualClosingQuantity(counted);
			if (input != null) {
				line.setNotes(input.notes() == null || input.notes().isBlank() ? null : input.notes().strip());
			}
			ledger.save(line);
			complete &= counted != null;
		}
		return complete;
	}


	private Map<UUID, Ingredient> findIngredients(Set<UUID> ids) {
		Map<UUID, Ingredient> found = ingredientRepository.findByIdIn(ids).stream()
				.collect(Collectors.toMap(Ingredient::getId, Function.identity()));
		if (found.size() != ids.size()) {
			throw new IngredientNotFoundException();
		}
		return found;
	}


	private static void requireNotClosed(InventoryPeriod period) {
		if (period.getStatus() == InventoryPeriodStatus.CLOSED) {
			throw new InventoryPeriodClosedException();
		}
	}


	private static void returnToDraft(InventoryPeriod period) {
		if (period.getStatus() == InventoryPeriodStatus.AWAITING_CLOSE) {
			period.setStatus(null);
		}
	}


	private static <T> Map<UUID, T> uniqueByIngredient(List<T> lines, Function<T, UUID> ingredientId) {
		Map<UUID, T> unique = new LinkedHashMap<>();
		for (T line : lines) {
			if (unique.put(ingredientId.apply(line), line) != null) {
				throw new DuplicateInventoryIngredientException();
			}
		}
		return unique;
	}


	private static YearMonth parseMonth(String month) {
		return month == null ? null : YearMonth.parse(month);
	}


	private static InventoryLineView toLineView(Row row, boolean closed) {
		InventoryLine stored = row.stored();
		Ingredient ingredient = row.ingredient();
		boolean valued = closed && stored != null;
		return new InventoryLineView(ingredient.getId(), ingredient.getName(), ingredient.getStandardUnit(),
				row.openingQuantity(), row.openingValue(), row.purchasedQuantity(), row.purchasedValue(),
				stored == null ? null : stored.getActualClosingQuantity(),
				valued ? stored.getAverageUnitPrice() : null, valued ? stored.getClosingValue() : null,
				valued ? stored.getConsumptionCost() : null, stored == null ? null : stored.getNotes());
	}
}
