package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class RefundBalances {
	public static final String BALANCES = """
			with refund_balances as (
				select c.id contract_id,m.id id,m.id meal_id,u.name customer_name,u.phone customer_phone,
					greatest(0,coalesce(money.net,0) -
						(case when x.meal_id is not null then x.retained_amount + x.agreed_additional_charge
							when c.status = 'EXPIRED' then 0 else coalesce(p.total,0) end)
						- coalesce(gear.compensation,0)) outstanding_refund,
					case when x.meal_id is not null then 'Nghĩa vụ sau hủy'
						when c.status = 'EXPIRED' then 'Tiền về sau hết hạn'
						else 'Số dư phải hoàn' end reason
				from contracts c join orders o on o.id = c.order_id
				join customers u on u.id = o.customer_id join meals m on m.order_id = o.id
				left join meal_prices p on p.meal_id = m.id
				left join meal_cancellations x on x.meal_id = m.id
				left join lateral (
					select sum(case when t.type = 'PAYMENT' then a.amount else -a.amount end) net
					from payment_allocations a join payment_transactions t on t.id = a.transaction_id
					where a.meal_id = m.id and t.status = 'SUCCEEDED'
				) money on true
				left join lateral (
					select sum(l.customer_liable_quantity * l.compensation_unit_price_snapshot) compensation
					from equipment_issues i join count_reports r on r.issue_id = i.id
					join count_lines l on l.count_report_id = r.id
					where i.meal_id = m.id and r.status = 'CONFIRMED'
				) gear on true
				where x.meal_id is not null or c.status = 'EXPIRED'
					or m.status in ('AWAITING_SETTLEMENT','COMPLETED')
					or exists (select 1 from payment_refund_obligations f
						join payment_allocations a on a.id = f.allocation_id where a.meal_id = m.id)
			)
			""";

	private final JdbcTemplate jdbc;

	public RefundBalances(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public BigDecimal due(UUID contract, UUID meal) {
		return jdbc.query(BALANCES + """
				select outstanding_refund from refund_balances where contract_id = ? and meal_id = ?
				""", (row, index) -> row.getBigDecimal(1), contract, meal).stream().findFirst().orElse(BigDecimal.ZERO);
	}


	public boolean belongs(UUID contract, UUID meal) {
		return Integer.valueOf(1).equals(jdbc.queryForObject("""
				select count(*) from meals m join contracts c on c.order_id = m.order_id
				where c.id = ? and m.id = ?
				""", Integer.class, contract, meal));
	}
}
