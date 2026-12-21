package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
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
public class EquipmentReporting {
	private static final String SOURCE = """
			with bounds as (select ?::timestamptz lo, ?::timestamptz hi),
			purchases as (
			  select l.equipment_type_id, sum(l.quantity) quantity from equipment_purchase_lines l
			  join equipment_purchases p on p.id=l.receipt_id cross join bounds b
			  where p.entered_at>=b.lo and p.entered_at<b.hi group by l.equipment_type_id
			), counts as (
			  select l.equipment_type_id, sum(c.damaged) damaged, sum(c.lost) lost,
			    sum(c.customer_liable_quantity*c.compensation_unit_price_snapshot) compensation
			  from count_lines c join count_reports r on r.id=c.count_report_id
			  join equipment_issue_lines l on l.id=c.issue_line_id cross join bounds b
			  where r.status='CONFIRMED' and r.counted_at>=b.lo and r.counted_at<b.hi group by l.equipment_type_id
			), actions as (
			  select h.equipment_type_id,
			    sum(case when h.type='RESTORE' then h.quantity else 0 end) restored,
			    sum(case when h.type='DISPOSE' then h.quantity else 0 end) disposed
			  from equipment_damage_handling h cross join bounds b
			  where h.occurred_at>=b.lo and h.occurred_at<b.hi group by h.equipment_type_id
			), equipment_report as (
			  select t.*,coalesce(p.quantity,0) purchased,coalesce(c.damaged,0) period_damaged,
			    coalesce(c.lost,0) lost,coalesce(c.compensation,0) period_compensation,
			    coalesce(a.restored,0) restored,coalesce(a.disposed,0) disposed
			  from equipment_types t left join purchases p on p.equipment_type_id=t.id
			  left join counts c on c.equipment_type_id=t.id left join actions a on a.equipment_type_id=t.id
			)
			""";

	private final JdbcTemplate jdbc;

	private final ReportAccess access;

	public EquipmentReporting(JdbcTemplate jdbc, ReportAccess access) {
		this.jdbc = jdbc;
		this.access = access;
	}


	public PageResponse<EquipmentReportRow> report(EquipmentReportFilter filter, PageQuery input) {
		access.require(Role.STOREKEEPER);
		if (filter == null) {
			throw ReportAccess.invalid();
		}
		var range = access.dates(filter.from(), filter.to());
		var page = PageQueries.toPageable(input, Sort.Order.asc("name"),
				Map.of("name", "name", "compensation", "period_compensation"));
		var args = new ArrayList<Object>();
		args.add(range.from());
		args.add(range.to());
		String where = " where true";
		if (filter.equipmentTypeId() != null) {
			where += " and id=?";
			args.add(filter.equipmentTypeId());
		}
		if (filter.belowMinimum() != null) {
			where += " and (ready<minimum)=?";
			args.add(filter.belowMinimum());
		}
		long total = jdbc.queryForObject(SOURCE + "select count(*) from equipment_report" + where, Long.class,
				args.toArray());
		String sort = page.getSort().stream().map(order -> order.getProperty() + " " + order.getDirection())
				.collect(Collectors.joining(","));
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var rows = jdbc.query(
				SOURCE + "select * from equipment_report" + where + " order by " + sort + " limit ? offset ?",
				(row, index) -> EquipmentReportRow.builder().equipmentTypeId(row.getObject("id", UUID.class))
						.name(row.getString("name")).unit(row.getString("unit")).ownedQuantity(row.getInt("owned"))
						.readyQuantity(row.getInt("ready")).inUseQuantity(row.getInt("in_use"))
						.damagedQuantity(row.getInt("damaged")).minimumQuantity(row.getInt("minimum"))
						.belowMinimum(row.getInt("ready") < row.getInt("minimum")).purchased(row.getLong("purchased"))
						.damagedDuringPeriod(row.getLong("period_damaged")).lost(row.getLong("lost"))
						.restored(row.getLong("restored")).disposed(row.getLong("disposed"))
						.compensation(row.getBigDecimal("period_compensation")).build(),
				args.toArray());
		int pages = (int) ((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}
}
