package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.IngredientNotFoundException;
import mastercookvn.mastercookvn.catalog.IngredientRepository;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryCountInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryCountLine;
import mastercookvn.mastercookvn.inventory.InventoryDtos.OpeningInventoryInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.OpeningInventoryLine;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Amount;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Row;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Snapshot;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class InventoryCountEntry {
	private final InventoryLedger ledger;

	private final IngredientRepository ingredientRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	public InventoryCountEntry(InventoryLedger ledger, IngredientRepository ingredientRepository,
			InventoryActors actors, BusinessClock clock) {
		this.ledger = ledger;
		this.ingredientRepository = ingredientRepository;
		this.actors = actors;
		this.clock = clock;
	}


	void opening(InventoryPeriod period, OpeningInventoryInput request) {
		YearMonth target = period.getMonth();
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
		if (period.getStatus() == InventoryPeriodStatus.AWAITING_CLOSE) {
			period.setStatus(null);
		}
	}


	void count(InventoryPeriod period, InventoryCountInput request) {
		Map<UUID, InventoryCountLine> submitted = uniqueByIngredient(request.lines(), InventoryCountLine::ingredientId);
		Snapshot snapshot = ledger.snapshot(period.getMonth(), period, submitted.keySet());
		if (!snapshot.openingKnown()) {
			throw new PreviousInventoryPeriodNotClosedException();
		}
		boolean complete = saveCounts(period, snapshot, submitted);
		if (!Boolean.TRUE.equals(request.submit())) {
			period.setStatus(null);
			return;
		}
		if (!complete) {
			throw new InventoryCountIncompleteException();
		}
		period.setStatus(InventoryPeriodStatus.AWAITING_CLOSE);
		period.setCountedBy(actors.current());
		period.setCountedAt(clock.now());
	}


	private boolean saveCounts(InventoryPeriod period, Snapshot snapshot, Map<UUID, InventoryCountLine> submitted) {
		boolean complete = true;
		for (Row row : snapshot.rows()) {
			InventoryCountLine input = submitted.get(row.ingredient().getId());
			InventoryLine line = row.stored() == null
					? InventoryLedger.newLine(period, row.ingredient())
					: row.stored();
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


	private static <T> Map<UUID, T> uniqueByIngredient(List<T> lines, Function<T, UUID> ingredientId) {
		Map<UUID, T> unique = new LinkedHashMap<>();
		for (T line : lines) {
			if (unique.put(ingredientId.apply(line), line) != null) {
				throw new DuplicateInventoryIngredientException();
			}
		}
		return unique;
	}
}
