package mastercookvn.mastercookvn.reporting;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ReviewQueries {
	private final JdbcTemplate jdbc;

	private final ReviewRecords records;

	public ReviewQueries(JdbcTemplate jdbc, ReviewRecords records) {
		this.jdbc = jdbc;
		this.records = records;
	}


	public PageResponse<ReviewView> list(ReviewFilter filter, PageQuery input) {
		validate(filter);
		var page = PageQueries.toPageable(input, Sort.Order.desc("entered_at"),
				Map.of("enteredAt", "entered_at", "rating", "rating", "id", "r.id"));
		String from = " from reviews r join meals m on m.id = r.meal_id where m.starts_at >= ? and m.starts_at < ?";
		var args = new ArrayList<Object>();
		args.add(BusinessClock.startOf(filter.from()));
		args.add(BusinessClock.startOf(filter.to().plusDays(1)));
		if (filter.rating() != null) {
			from += " and r.rating = ?";
			args.add(filter.rating());
		}
		if (filter.eventType() != null) {
			from += " and m.event_type = ?";
			args.add(filter.eventType());
		}
		long total = jdbc.queryForObject("select count(*)" + from, Long.class, args.toArray());
		String sorting = page.getSort().stream().map(order -> order.getProperty() + " " + order.getDirection())
				.collect(Collectors.joining(","));
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var rows = jdbc.queryForList("select r.id" + from + " order by " + sorting + " limit ? offset ?", UUID.class,
				args.toArray()).stream().map(records::byId).toList();
		int pages = Math.toIntExact((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}


	private static void validate(ReviewFilter filter) {
		if (filter == null || filter.from() == null || filter.to() == null || filter.from().isAfter(filter.to())
				|| filter.rating() != null && (filter.rating() < 1 || filter.rating() > 5)) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_REVIEW_FILTER",
					"Bộ lọc đánh giá không hợp lệ.");
		}
	}
}
