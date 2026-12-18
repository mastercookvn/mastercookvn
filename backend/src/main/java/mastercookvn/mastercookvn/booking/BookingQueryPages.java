package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingQueryPages {
	private static final String ORDER_ROWS = """
			from orders o join customers c on c.id = o.customer_id
			join lateral (
				select count(*) meal_count, min(m.starts_at) first_meal_at, coalesce(sum(p.total), 0) total
				from meals m left join meal_prices p on p.meal_id = m.id where m.order_id = o.id
			) a on true
			left join contracts ct on ct.order_id = o.id
			""";

	private final JdbcTemplate jdbc;

	public BookingQueryPages(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public PageResponse<OrderSummary> orders(OrderScope scope, PageQuery request) {
		var page = PageQueries.toPageable(request, Sort.Order.desc("o.created_at"),
				Map.of("createdAt", "o.created_at", "code", "o.code", "firstMealAt", "a.first_meal_at"));
		var filter = orderFilter(scope);
		Long count = jdbc.queryForObject("select count(*) " + ORDER_ROWS + filter.sql(), Long.class,
				filter.args().toArray());
		var args = new ArrayList<>(filter.args());
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var items = jdbc.query("""
				select o.id, o.code, o.customer_id, c.name, c.phone, o.channel, o.status, o.created_at,
					a.meal_count, a.first_meal_at, a.total, ct.id contract_id
				""" + ORDER_ROWS + filter.sql() + sort(page, "o.id") + " limit ? offset ?",
				(row, index) -> new OrderSummary(row.getObject("id", UUID.class), row.getString("code"),
						row.getObject("customer_id", UUID.class), row.getString("name"), row.getString("phone"),
						OrderChannel.valueOf(row.getString("channel")), OrderStatus.valueOf(row.getString("status")),
						row.getObject("created_at", OffsetDateTime.class), row.getInt("meal_count"),
						row.getObject("first_meal_at", OffsetDateTime.class), row.getBigDecimal("total"),
						row.getObject("contract_id", UUID.class)),
				args.toArray());
		return response(items, count, page);
	}


	private SqlFilter orderFilter(OrderScope scope) {
		var sql = new StringBuilder(" where true");
		var args = new ArrayList<Object>();
		var filter = scope.filter();
		UUID customer = scope.customerId() == null ? filter.customerId() : scope.customerId();
		if (customer != null) {
			sql.append(" and o.customer_id = ?");
			args.add(customer);
		}
		if (filter.status() != null) {
			sql.append(" and o.status = ?");
			args.add(filter.status().name());
		}
		String pattern = SearchPatterns.contains(filter.q());
		if (pattern != null) {
			sql.append(
					" and (lower(o.code) like ? escape '\\' or lower(c.name) like ? escape '\\' or c.phone like ? escape '\\')");
			args.addAll(List.of(pattern, pattern, pattern));
		}
		if (filter.mealFrom() != null || filter.mealTo() != null) {
			sql.append(" and exists (select 1 from meals d where d.order_id = o.id");
			appendDates(sql, args, new DateRange(filter.mealFrom(), filter.mealTo()), "d.starts_at");
			sql.append(")");
		}
		return new SqlFilter(sql.toString(), args);
	}


	public PageResponse<MealSummary> meals(MealFilter filter, PageQuery request) {
		if (filter.from() == null || filter.to() == null || filter.from().isAfter(filter.to())) {
			throw new InvalidBookingException("Khoảng ngày tra cứu bữa tiệc không hợp lệ.");
		}
		var page = PageQueries.toPageable(request, Sort.Order.asc("m.starts_at"), Map.of("startsAt", "m.starts_at"));
		var sql = new StringBuilder(" from meals m left join contracts ct on ct.order_id = m.order_id where true");
		var args = new ArrayList<Object>();
		appendDates(sql, args, new DateRange(filter.from(), filter.to()), "m.starts_at");
		if (filter.status() != null) {
			sql.append(" and m.status = ?");
			args.add(filter.status().name());
		}
		Long count = jdbc.queryForObject("select count(*)" + sql, Long.class, args.toArray());
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var items = jdbc.query("select m.*, ct.id contract_id" + sql + sort(page, "m.id") + " limit ? offset ?",
				(row, index) -> new MealSummary(row.getObject("id", UUID.class), row.getObject("order_id", UUID.class),
						row.getObject("contract_id", UUID.class), row.getString("event_type"), row.getString("address"),
						row.getObject("starts_at", OffsetDateTime.class),
						row.getObject("ends_at", OffsetDateTime.class), MealStatus.valueOf(row.getString("status")),
						row.getInt("serving_tables"), row.getInt("setup_tables"), Map.of()),
				args.toArray());
		var positions = positions(items.stream().map(MealSummary::id).toList());
		var populated = items.stream()
				.map(meal -> new MealSummary(meal.id(), meal.orderId(), meal.contractId(), meal.eventType(),
						meal.address(), meal.startsAt(), meal.endsAt(), meal.status(), meal.servingTables(),
						meal.setupTables(), positions.getOrDefault(meal.id(), Map.of())))
				.toList();
		return response(populated, count, page);
	}


	public ContractLink contract(UUID orderId) {
		return jdbc
				.query("""
						select id, case when status = 'AWAITING_CONFIRMATION_AND_DEPOSIT' then deposit_deadline end hold_deadline
						from contracts where order_id = ?
						""",
						(row, index) -> new ContractLink(row.getObject("id", UUID.class),
								row.getObject("hold_deadline", OffsetDateTime.class)),
						orderId)
				.stream().findFirst().orElse(new ContractLink(null, null));
	}


	private Map<UUID, Map<StaffPosition, Integer>> positions(List<UUID> ids) {
		var positions = new HashMap<UUID, Map<StaffPosition, Integer>>();
		if (!ids.isEmpty()) {
			String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(","));
			jdbc.query("select meal_id, position, quantity from meal_planned_staff where meal_id in (" + placeholders
					+ ")", (row, index) -> {
						positions.computeIfAbsent(row.getObject("meal_id", UUID.class), id -> new HashMap<>())
								.put(StaffPosition.valueOf(row.getString("position")), row.getInt("quantity"));
						return row.getObject("meal_id", UUID.class);
					}, ids.toArray());
		}
		return positions;
	}


	private static void appendDates(StringBuilder sql, List<Object> args, DateRange range, String column) {
		var from = range.from();
		var to = range.to();
		if (from != null && to != null && from.isAfter(to)) {
			throw new InvalidBookingException("Khoảng ngày tra cứu không hợp lệ.");
		}
		if (from != null) {
			sql.append(" and ").append(column).append(" >= ?");
			args.add(BusinessClock.startOf(from));
		}
		if (to != null) {
			sql.append(" and ").append(column).append(" < ?");
			args.add(BusinessClock.startOf(to.plusDays(1)));
		}
	}


	private static String sort(Pageable page, String idColumn) {
		return " order by " + page.getSort().stream()
				.map(order -> (order.getProperty().equals("id") ? idColumn : order.getProperty()) + " "
						+ order.getDirection())
				.collect(Collectors.joining(", "));
	}


	private static <T> PageResponse<T> response(List<T> items, long count, Pageable page) {
		int totalPages = (int) ((count + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(items, page.getPageNumber(), page.getPageSize(), count, totalPages,
				page.getOffset() + items.size() < count);
	}

	public record OrderScope(OrderFilter filter, UUID customerId) {
	}
	public record MealFilter(LocalDate from, LocalDate to, MealStatus status) {
	}
	public record ContractLink(UUID id, OffsetDateTime holdDeadline) {
	}
	private record SqlFilter(String sql, List<Object> args) {
	}
	private record DateRange(LocalDate from, LocalDate to) {
	}
}
