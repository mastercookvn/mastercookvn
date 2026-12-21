package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class RevenueReporting {
	private static final String SOURCE = """
			with bounds as (
			    select cast(? as timestamptz) lo,cast(? as timestamptz) hi,cast(? as text) event_type
			), amounts as (
			    select m.starts_at at time zone 'Asia/Ho_Chi_Minh' moment,
			           p.dish_amount dish,p.service_amount service,p.delivery_fee delivery,
			           p.surcharge surcharge,p.tax_amount tax,0::numeric compensation,
			           0::numeric payments,0::numeric refunds,0::numeric retained
			    from meals m join meal_prices p on p.meal_id=m.id cross join bounds b
			    where m.status in ('AWAITING_COUNT','AWAITING_SETTLEMENT','COMPLETED')
			      and m.starts_at>=b.lo and m.starts_at<b.hi and (b.event_type is null or m.event_type=b.event_type)
			    union all
			    select t.occurred_at at time zone 'Asia/Ho_Chi_Minh',0,0,0,0,0,0,
			           case when t.type='PAYMENT' then a.amount else 0 end,
			           case when t.type='REFUND' then a.amount else 0 end,0
			    from payment_transactions t join payment_allocations a on a.transaction_id=t.id
			    join meals m on m.id=a.meal_id cross join bounds b
			    where t.status='SUCCEEDED' and t.occurred_at>=b.lo and t.occurred_at<b.hi
			      and (b.event_type is null or m.event_type=b.event_type)
			    union all
			    select r.counted_at at time zone 'Asia/Ho_Chi_Minh',0,0,0,0,0,
			           l.customer_liable_quantity*l.compensation_unit_price_snapshot,0,0,0
			    from count_reports r join count_lines l on l.count_report_id=r.id
			    join equipment_issues i on i.id=r.issue_id join meals m on m.id=i.meal_id cross join bounds b
			    where r.status='CONFIRMED' and r.counted_at>=b.lo and r.counted_at<b.hi
			      and (b.event_type is null or m.event_type=b.event_type)
			    union all
			    select c.requested_at at time zone 'Asia/Ho_Chi_Minh',0,0,0,0,0,0,0,0,c.retained_amount
			    from meal_cancellations c join meals m on m.id=c.meal_id cross join bounds b
			    where c.requested_at>=b.lo and c.requested_at<b.hi
			      and (b.event_type is null or m.event_type=b.event_type)
			)
			""";

	private static final String SUMS = """
			coalesce(sum(dish),0) dish,coalesce(sum(service),0) service,
			coalesce(sum(delivery),0) delivery,coalesce(sum(surcharge),0) surcharge,
			coalesce(sum(tax),0) tax,coalesce(sum(compensation),0) compensation,
			coalesce(sum(payments),0) payments,coalesce(sum(refunds),0) refunds,
			coalesce(sum(retained),0) retained
			""";

	private final JdbcTemplate jdbc;

	private final ReportAccess access;

	public RevenueReporting(JdbcTemplate jdbc, ReportAccess access) {
		this.jdbc = jdbc;
		this.access = access;
	}


	public RevenueReportView report(RevenueFilter filter, PageQuery input) {
		access.require(Role.ACCOUNTANT);
		if (filter == null) {
			throw ReportAccess.invalid();
		}
		var range = access.dates(filter.from(), filter.to());
		var page = PageQueries.toPageable(input, Sort.Order.asc("period"), Map.of("periodStartsOn", "period"));
		var args = new ArrayList<Object>(Arrays.asList(range.from(), range.to(), filter.eventType()));
		var totals = jdbc.queryForObject(SOURCE + "select " + SUMS + " from amounts", (row, index) -> totals(row),
				args.toArray());
		String unit = filter.groupBy() == ReportGrouping.DAY ? "day" : "month";
		String grouped = SOURCE + ", grouped as (select date_trunc('" + unit + "',moment)::date period," + SUMS
				+ " from amounts group by 1) ";
		long count = jdbc.queryForObject(grouped + "select count(*) from grouped", Long.class, args.toArray());
		String order = page.getSort().stream().map(
				sort -> (sort.getProperty().equals("id") ? "period" : sort.getProperty()) + " " + sort.getDirection())
				.collect(Collectors.joining(","));
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var rows = jdbc.query(grouped + "select * from grouped order by " + order + " limit ? offset ?",
				(row, index) -> new RevenueRow(row.getDate("period").toLocalDate(), totals(row)), args.toArray());
		int pages = Math.toIntExact((count + page.getPageSize() - 1) / page.getPageSize());
		return new RevenueReportView(totals, new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), count,
				pages, page.getPageNumber() + 1 < pages));
	}


	private static RevenueTotals totals(ResultSet row) throws SQLException {
		return RevenueTotals.builder().dishRevenue(row.getBigDecimal("dish"))
				.serviceRevenue(row.getBigDecimal("service")).deliveryRevenue(row.getBigDecimal("delivery"))
				.surchargeRevenue(row.getBigDecimal("surcharge")).tax(row.getBigDecimal("tax"))
				.compensation(row.getBigDecimal("compensation")).payments(row.getBigDecimal("payments"))
				.refunds(row.getBigDecimal("refunds")).retainedCancellationMoney(row.getBigDecimal("retained")).build();
	}
}
