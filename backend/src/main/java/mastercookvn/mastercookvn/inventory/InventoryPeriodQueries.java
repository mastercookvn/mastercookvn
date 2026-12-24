package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.inventory.InventoryLedger.toApiStatus;
import static mastercookvn.mastercookvn.inventory.InventoryLedger.toView;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import jakarta.persistence.criteria.Predicate;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryLineView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryPeriodView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.TargetFoodCostSuggestionView;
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

@Lazy
@Service
@Profile("!api-review")
public class InventoryPeriodQueries {
	private static final String INGREDIENT_NAME = "ingredientName";

	private final InventoryLedger ledger;

	private final InventoryPeriodRepository periodRepository;

	private final PricingSettings pricingSettings;

	public InventoryPeriodQueries(InventoryLedger ledger, InventoryPeriodRepository periodRepository,
			PricingSettings pricingSettings) {
		this.ledger = ledger;
		this.periodRepository = periodRepository;
		this.pricingSettings = pricingSettings;
	}


	PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth, ApiTypes.InventoryPeriodStatus status,
			PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("month"), Set.of("month"));
		InventoryPeriodStatus domainStatus = status == null ? null : InventoryPeriodStatus.valueOf(status.name());
		YearMonth from = parseMonth(fromMonth);
		YearMonth to = parseMonth(toMonth);
		return PageQueries.toResponse(periodRepository.findAll((root, query, builder) -> {
			var predicates = new ArrayList<Predicate>();
			if (from != null) {
				predicates.add(builder.greaterThanOrEqualTo(root.get("month"), from));
			}
			if (to != null) {
				predicates.add(builder.lessThanOrEqualTo(root.get("month"), to));
			}
			if (domainStatus != null) {
				predicates.add(builder.equal(root.get("status"), domainStatus));
			}
			return builder.and(predicates.toArray(Predicate[]::new));
		}, pageable), InventoryLedger::toView);
	}


	InventoryPeriodView period(String month) {
		return toView(periodRepository.findByMonth(YearMonth.parse(month))
				.orElseThrow(InventoryPeriodNotFoundException::new));
	}


	PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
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
				.sorted(byName.thenComparing(row -> row.ingredient().getId())).map(row -> toLineView(row, closed))
				.toList();
		int from = (int) Math.min(pageable.getOffset(), rows.size());
		int to = Math.min(from + pageable.getPageSize(), rows.size());
		return PageQueries.toResponse(new PageImpl<>(rows.subList(from, to), pageable, rows.size()),
				Function.identity());
	}


	TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		YearMonth source = YearMonth.parse(month);
		Optional<InventoryPeriod> period = periodRepository.findByMonth(source);
		InventoryPeriodStatus status = period.map(InventoryPeriod::getStatus).orElse(null);
		BigDecimal actual = period.map(InventoryPeriod::getActualFoodCost).orElse(null);
		boolean usable = status == InventoryPeriodStatus.CLOSED && actual != null && actual.signum() > 0;
		return new TargetFoodCostSuggestionView(source, source.plusMonths(1), toApiStatus(status),
				pricingSettings.current().targetFoodCost(), usable ? actual : null);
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
				stored == null ? null : stored.getActualClosingQuantity(), valued ? stored.getAverageUnitPrice() : null,
				valued ? stored.getClosingValue() : null, valued ? stored.getConsumptionCost() : null,
				stored == null ? null : stored.getNotes());
	}
}
