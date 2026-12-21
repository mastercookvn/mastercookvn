package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class DashboardReporting {
	private final JdbcTemplate jdbc;

	private final ReportAccess access;

	private final DashboardSources sources;

	private final BusinessClock clock;

	public DashboardReporting(JdbcTemplate jdbc, ReportAccess access, DashboardSources sources, BusinessClock clock) {
		this.jdbc = jdbc;
		this.access = access;
		this.sources = sources;
		this.clock = clock;
	}


	public DashboardView counts(LocalDate from, LocalDate to) {
		var allowed = DashboardPermissions.allowed();
		var range = access.dates(from, to);
		access.expire();
		var now = clock.now();
		var counts = allowed.stream().map(block -> {
			var source = sources.source(block, range, now);
			long total = jdbc.queryForObject(source.prefix() + " select count(*) from (" + source.query() + ") items",
					Long.class, source.parameters().toArray());
			return new DashboardCount(block, total);
		}).toList();
		return DashboardView.builder().from(from).to(to).generatedAt(now).counts(counts).build();
	}


	public PageResponse<DashboardItem> items(DashboardBlock block, LocalDate from, LocalDate to, PageQuery input) {
		if (block == null || !DashboardPermissions.allowed().contains(block)) {
			throw new AccessDeniedException("Không có quyền xem khối công việc này.");
		}
		var range = access.dates(from, to);
		var page = PageQueries.toPageable(input, Sort.Order.asc("due_at"),
				Map.of("dueAt", "due_at", "code", "code", "id", "id"));
		access.expire();
		var source = sources.source(block, range, clock.now());
		String query = source.prefix() + " select %s from (" + source.query() + ") items";
		long total = jdbc.queryForObject(query.formatted("count(*)"), Long.class, source.parameters().toArray());
		var args = new ArrayList<>(source.parameters());
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var sorting = page.getSort().stream()
				.map(order -> order.getProperty() + " " + order.getDirection() + " nulls last")
				.collect(Collectors.joining(","));
		var rows = jdbc.query(query.formatted("*") + " order by " + sorting + " limit ? offset ?",
				(row, index) -> DashboardItem.builder().id(row.getObject("id", UUID.class)).code(row.getString("code"))
						.orderId(row.getObject("order_id", UUID.class)).mealId(row.getObject("meal_id", UUID.class))
						.contractId(row.getObject("contract_id", UUID.class)).label(row.getString("label"))
						.dueAt(row.getObject("due_at", OffsetDateTime.class)).build(),
				args.toArray());
		int pages = Math.toIntExact((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}
}
