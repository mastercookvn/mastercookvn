package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SettlementBalances {
	private final JdbcTemplate jdbc;

	public SettlementBalances(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public ContractDtos.SettlementView view(UUID meal) {
		var rows = jdbc.query("""
				select m.id, coalesce(p.total,0) current_value,
				case when c.status = 'EXPIRED' then 0
				     else x.retained_amount + x.agreed_additional_charge end cancellation_value,
				coalesce(money.payments,0) payments, coalesce(money.refunds,0) refunds,
				coalesce(comp.amount,0) compensation,
				(e.id is null or (e.status = 'COUNTED' and r.status = 'CONFIRMED')) counted,
				s.status, s.closed_at, s.closed_by_id
				from meals m left join meal_prices p on p.meal_id = m.id
				join contracts c on c.order_id = m.order_id
				left join meal_cancellations x on x.meal_id = m.id
				left join equipment_issues e on e.meal_id = m.id and e.status in ('ISSUED','COUNTED')
				left join count_reports r on r.issue_id = e.id
				left join meal_settlements s on s.meal_id = m.id
				left join lateral (
				  select sum(a.amount) filter(where t.type = 'PAYMENT') payments,
				         sum(a.amount) filter(where t.type = 'REFUND') refunds
				  from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				  where a.meal_id = m.id and t.status = 'SUCCEEDED'
				) money on true
				left join lateral (
				  select sum(l.customer_liable_quantity * l.compensation_unit_price_snapshot) amount
				  from count_lines l join count_reports cr on cr.id = l.count_report_id
				  where cr.issue_id = e.id and cr.status = 'CONFIRMED'
				) comp on true where m.id = ?
				""", (row, index) -> {
			BigDecimal current = row.getBigDecimal("current_value");
			BigDecimal cancelled = row.getBigDecimal("cancellation_value");
			BigDecimal compensation = row.getBigDecimal("compensation");
			BigDecimal payable = (cancelled == null ? current : cancelled).add(compensation);
			BigDecimal payments = row.getBigDecimal("payments");
			BigDecimal refunds = row.getBigDecimal("refunds");
			return ContractDtos.SettlementView.builder().mealId(meal).currentValue(current)
					.postCancellationObligation(cancelled).compensation(compensation).totalPayable(payable)
					.payments(payments).refunds(refunds).balance(payable.subtract(payments).add(refunds))
					.equipmentCountComplete(row.getBoolean("counted")).closed("CLOSED".equals(row.getString("status")))
					.closedById(row.getObject("closed_by_id", UUID.class))
					.closedAt(row.getObject("closed_at", OffsetDateTime.class)).build();
		}, meal);
		return rows.stream().findFirst().orElseThrow(BookingNotFoundException::new);
	}
}
