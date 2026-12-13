package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.application.BusinessClock.startOf;
import static mastercookvn.mastercookvn.inventory.InventoryLedger.toView;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.inventory.InventoryDtos.CountReturnInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryPeriodView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PeriodReopenInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PeriodReopenView;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Row;
import mastercookvn.mastercookvn.inventory.InventoryLedger.Snapshot;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Closing, returning and reopening monthly inventory periods. Periods are always locked from the earlier month to
 * the later one, so closing a month and reopening its predecessor cannot interleave.
 */
@Service
@Profile("!api-review")
public class InventoryClosingService {
	static final Set<MealStatus> SERVED_MEALS = EnumSet.of(MealStatus.AWAITING_COUNT,
			MealStatus.AWAITING_SETTLEMENT, MealStatus.COMPLETED);

	static final Set<MealStatus> UNFINISHED_MEALS = EnumSet.of(MealStatus.PLANNED, MealStatus.CONFIRMED,
			MealStatus.PREPARING, MealStatus.SERVING);

	private final InventoryLedger ledger;

	private final InventoryPeriodRepository periodRepository;

	private final InventoryPeriodEventRepository eventRepository;

	private final MealRevenueRepository mealRevenueRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public InventoryClosingService(InventoryLedger ledger, InventoryPeriodRepository periodRepository,
			InventoryPeriodEventRepository eventRepository, MealRevenueRepository mealRevenueRepository,
			InventoryActors actors, BusinessClock clock) {
		this.ledger = ledger;
		this.periodRepository = periodRepository;
		this.eventRepository = eventRepository;
		this.mealRevenueRepository = mealRevenueRepository;
		this.actors = actors;
		this.clock = clock;
	}


	@Transactional
	public InventoryPeriodView close(String month, UUID idempotencyKey) {
		YearMonth target = YearMonth.parse(month);
		if (!ledger.isFirstPeriod(target)) {
			periodRepository.findByMonthForUpdate(target.minusMonths(1));
		}
		InventoryPeriod period = lockExisting(target);
		if (period.getStatus() == InventoryPeriodStatus.CLOSED
				&& idempotencyKey.equals(period.getCloseIdempotencyKey())) {
			return toView(period);
		}
		requireClosable(period, idempotencyKey);
		Snapshot snapshot = ledger.snapshot(target, period);
		if (!snapshot.openingKnown()) {
			throw new PreviousInventoryPeriodNotClosedException();
		}
		OffsetDateTime from = startOf(target);
		OffsetDateTime to = startOf(target.plusMonths(1));
		if (mealRevenueRepository.countBlockingMeals(from, to, SERVED_MEALS, UNFINISHED_MEALS) > 0) {
			throw new UnfinishedMealsInPeriodException();
		}
		BigDecimal consumption = valueLines(snapshot);
		BigDecimal revenue = mealRevenueRepository.sumDishAmount(from, to, SERVED_MEALS);
		period.setDishRevenue(revenue);
		period.setConsumptionCost(consumption);
		period.setActualFoodCost(InventoryValuation.foodCost(consumption, revenue));
		period.setIngredientProfit(revenue.subtract(consumption));
		period.setStatus(InventoryPeriodStatus.CLOSED);
		period.setClosedBy(actors.current());
		period.setClosedAt(clock.now());
		period.setCloseIdempotencyKey(idempotencyKey);
		return toView(period);
	}


	@Transactional
	public InventoryPeriodView returnToCount(String month, CountReturnInput request) {
		InventoryPeriod period = lockExisting(YearMonth.parse(month));
		if (period.getStatus() != InventoryPeriodStatus.AWAITING_CLOSE) {
			throw new InventoryPeriodNotAwaitingCloseException();
		}
		period.setStatus(null);
		recordEvent(period, InventoryPeriodEventType.RETURNED_TO_COUNT, request.reason(), null);
		return toView(period);
	}


	@Transactional
	public PeriodReopenView reopen(String month, UUID idempotencyKey, PeriodReopenInput request) {
		YearMonth target = YearMonth.parse(month);
		var replay = eventRepository.findByIdempotencyKey(idempotencyKey);
		if (replay.isPresent()) {
			if (replay.get().getEventType() != InventoryPeriodEventType.REOPENED
					|| !replay.get().getPeriod().getMonth().equals(target)) {
				throw new IdempotencyKeyReusedException();
			}
			return new PeriodReopenView(target, List.of());
		}
		InventoryPeriod period = lockExisting(target);
		if (period.getStatus() != InventoryPeriodStatus.CLOSED) {
			throw new InventoryPeriodNotClosedException();
		}
		if (periodRepository.existsByMonthGreaterThanAndStatus(target, InventoryPeriodStatus.CLOSED)) {
			throw new LaterInventoryPeriodClosedException();
		}
		// Later periods take their opening stock from this one, so their submitted counts must be checked again.
		List<YearMonth> invalidated = periodRepository.findLaterForUpdate(target).stream().map(later -> {
			later.setStatus(null);
			return later.getMonth();
		}).toList();
		clearClosing(period);
		recordEvent(period, InventoryPeriodEventType.REOPENED, request.reason(), idempotencyKey);
		return new PeriodReopenView(target, invalidated);
	}


	private InventoryPeriod lockExisting(YearMonth month) {
		return periodRepository.findByMonthForUpdate(month).orElseThrow(InventoryPeriodNotFoundException::new);
	}


	private void requireClosable(InventoryPeriod period, UUID idempotencyKey) {
		if (period.getStatus() == InventoryPeriodStatus.CLOSED) {
			throw new InventoryPeriodClosedException();
		}
		if (period.getStatus() != InventoryPeriodStatus.AWAITING_CLOSE) {
			throw new InventoryPeriodNotAwaitingCloseException();
		}
		if (periodRepository.findByCloseIdempotencyKey(idempotencyKey).isPresent()) {
			throw new IdempotencyKeyReusedException();
		}
	}


	/** Values every line with the monthly weighted average and returns the total consumption. */
	private BigDecimal valueLines(Snapshot snapshot) {
		BigDecimal consumption = BigDecimal.ZERO;
		for (Row row : snapshot.rows()) {
			InventoryLine line = row.stored();
			if (line == null || line.getActualClosingQuantity() == null) {
				throw new InventoryCountIncompleteException();
			}
			InventoryLedger.requireWithinAvailable(row.ingredient(), line.getActualClosingQuantity(),
					row.openingQuantity(), row.purchasedQuantity());
			InventoryLedger.applyTotals(line, row);
			InventoryValuation.Result result = InventoryValuation.value(row.openingQuantity(), row.openingValue(),
					row.purchasedQuantity(), row.purchasedValue(), line.getActualClosingQuantity());
			line.setAverageUnitPrice(result.averageUnitPrice());
			line.setClosingValue(result.closingValue());
			line.setConsumptionCost(result.consumptionCost());
			ledger.save(line);
			consumption = consumption.add(result.consumptionCost());
		}
		return consumption;
	}


	private void clearClosing(InventoryPeriod period) {
		for (InventoryLine line : ledger.storedLines(period).values()) {
			line.setAverageUnitPrice(null);
			line.setClosingValue(null);
			line.setConsumptionCost(null);
		}
		period.setStatus(null);
		period.setDishRevenue(null);
		period.setConsumptionCost(null);
		period.setActualFoodCost(null);
		period.setIngredientProfit(null);
		period.setClosedBy(null);
		period.setClosedAt(null);
		period.setCloseIdempotencyKey(null);
	}


	private void recordEvent(InventoryPeriod period, InventoryPeriodEventType type, String reason,
			UUID idempotencyKey) {
		InventoryPeriodEvent event = new InventoryPeriodEvent();
		event.setPeriod(period);
		event.setEventType(type);
		event.setReason(reason.strip());
		event.setActor(actors.current());
		event.setOccurredAt(clock.now());
		event.setIdempotencyKey(idempotencyKey);
		eventRepository.save(event);
	}
}
