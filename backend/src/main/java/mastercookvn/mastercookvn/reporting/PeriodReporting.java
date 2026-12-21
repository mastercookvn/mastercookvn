package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.settings.PricingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PeriodReporting {
	private final JdbcTemplate jdbc;

	private final ReportAccess access;

	private final PricingSettings pricing;

	public PeriodReporting(JdbcTemplate jdbc, ReportAccess access, PricingSettings pricing) {
		this.jdbc = jdbc;
		this.access = access;
		this.pricing = pricing;
	}


	public PageResponse<FoodCostRow> foodCost(String from, String to, PageQuery input) {
		access.require(Role.ACCOUNTANT);
		var start = access.month(from);
		var end = access.month(to);
		if (start.isAfter(end)) {
			throw ReportAccess.invalid();
		}
		var page = PageQueries.toPageable(input, Sort.Order.asc("month"), Map.of("month", "month"));
		long count = jdbc.queryForObject("select count(*) from inventory_periods where month between ? and ?",
				Long.class, start.atDay(1), end.atDay(1));
		String order = page.getSort().stream().map(sort -> sort.getProperty() + " " + sort.getDirection())
				.collect(Collectors.joining(","));
		var target = pricing.current().targetFoodCost();
		var rows = jdbc.query(
				"select * from inventory_periods where month between ? and ? order by " + order + " limit ? offset ?",
				(row, index) -> {
					boolean closed = "CLOSED".equals(row.getString("status"));
					return FoodCostRow.builder().month(YearMonth.from(row.getDate("month").toLocalDate()))
							.status(row.getString("status") == null
									? null
									: InventoryPeriodStatus.valueOf(row.getString("status")))
							.dishRevenue(closed ? row.getBigDecimal("dish_revenue") : null)
							.consumptionCost(closed ? row.getBigDecimal("consumption_cost") : null)
							.actualFoodCost(closed ? row.getBigDecimal("actual_food_cost") : null)
							.targetFoodCost(target)
							.ingredientProfit(closed ? row.getBigDecimal("ingredient_profit") : null).build();
				}, start.atDay(1), end.atDay(1), page.getPageSize(), page.getOffset());
		int pages = Math.toIntExact((count + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), count, pages,
				page.getPageNumber() + 1 < pages);
	}


	public BookingStatisticsView bookings(LocalDate from, LocalDate to, String eventType) {
		access.require(Role.ACCOUNTANT);
		var range = access.dates(from, to);
		Object[] args = {range.from(), range.to(), eventType, eventType};
		String meals = " from meals m where m.starts_at>=? and m.starts_at<? and (?::text is null or m.event_type=?)";
		var mealCounts = new EnumMap<MealStatus, Long>(MealStatus.class);
		jdbc.query("select m.status,count(*) n" + meals + " group by m.status", row -> {
			mealCounts.put(MealStatus.valueOf(row.getString("status")), row.getLong("n"));
		}, args);
		var orderCounts = new EnumMap<OrderStatus, Long>(OrderStatus.class);
		jdbc.query("select o.status,count(distinct o.id) n from orders o join meals m on m.order_id=o.id"
				+ meals.replace(" from meals m", "") + " group by o.status", row -> {
					orderCounts.put(OrderStatus.valueOf(row.getString("status")), row.getLong("n"));
				}, args);
		var distribution = new HashMap<Integer, Long>();
		jdbc.query("select r.rating,count(*) n from reviews r join meals m on m.id=r.meal_id"
				+ meals.replace(" from meals m", "") + " group by r.rating", row -> {
					distribution.put(row.getInt("rating"), row.getLong("n"));
				}, args);
		long total = mealCounts.values().stream().mapToLong(Long::longValue).sum();
		long cancelled = mealCounts.getOrDefault(MealStatus.CANCELLED, 0L);
		long reviews = distribution.values().stream().mapToLong(Long::longValue).sum();
		long sum = distribution.entrySet().stream().mapToLong(entry -> entry.getKey() * entry.getValue()).sum();
		return BookingStatisticsView.builder().ordersByStatus(Map.copyOf(orderCounts))
				.mealsByStatus(Map.copyOf(mealCounts)).cancelledMealCount(cancelled).mealCount(total)
				.mealCancellationRate(total == 0
						? null
						: BigDecimal.valueOf(cancelled).divide(BigDecimal.valueOf(total), 8, RoundingMode.HALF_UP))
				.reviewCount(reviews)
				.averageRating(reviews == 0
						? null
						: BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(reviews), 8, RoundingMode.HALF_UP))
				.ratingDistribution(Map.copyOf(distribution)).build();
	}
}
