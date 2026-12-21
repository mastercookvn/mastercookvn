package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.reporting.ReportingDtos.DashboardBlock.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mastercookvn.mastercookvn.reporting.ReportingDtos.DashboardBlock;
import mastercookvn.mastercookvn.payments.RefundBalances;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class DashboardSources {
	private static final String ORDER_FIELDS = """
			select o.id,o.code,o.id order_id,null::uuid meal_id,null::uuid contract_id,
			  c.name label,min(m.starts_at) due_at
			from orders o join customers c on c.id=o.customer_id join meals m on m.order_id=o.id cross join bounds b
			where o.status='PENDING' and m.starts_at>=b.lo and m.starts_at<b.hi
			""";

	private static final String CONTRACT_FIELDS = """
			select c.id,c.number code,o.id order_id,null::uuid meal_id,c.id contract_id,
			  u.name label,c.deposit_deadline due_at
			from contracts c join orders o on o.id=c.order_id join customers u on u.id=o.customer_id cross join bounds b
			where c.status='AWAITING_CONFIRMATION_AND_DEPOSIT' and c.deposit_deadline>b.now
			  and exists(select 1 from meals m where m.order_id=o.id and m.starts_at>=b.lo and m.starts_at<b.hi)
			""";

	private static final String MEAL_FIELDS = """
			select m.id,o.code,o.id order_id,m.id meal_id,c.id contract_id,m.event_type label,m.starts_at due_at
			from meals m join orders o on o.id=m.order_id join contracts c on c.order_id=o.id cross join bounds b
			where m.starts_at>=b.lo and m.starts_at<b.hi
			""";

	private static final Map<DashboardBlock, String> QUERIES = Map.ofEntries(
			Map.entry(ORDERS_AWAITING_SURVEY, ORDER_FIELDS + """
					  and exists(select 1 from meals x where x.order_id=o.id
					    and not exists(select 1 from site_surveys s where s.meal_id=x.id))
					  group by o.id,o.code,c.name
					"""), Map.entry(ORDERS_AWAITING_ACCEPTANCE, ORDER_FIELDS + """
					  and not exists(select 1 from meals x where x.order_id=o.id
					    and not exists(select 1 from site_surveys s where s.meal_id=x.id))
					  group by o.id,o.code,c.name
					"""), Map.entry(CONTRACTS_EXPIRING, CONTRACT_FIELDS),
			Map.entry(CONTRACTS_AWAITING_CONFIRMATION,
					CONTRACT_FIELDS
							+ " and not exists(select 1 from document_confirmations d where d.contract_id=c.id)"),
			Map.entry(CONTRACTS_AWAITING_DEPOSIT,
					CONTRACT_FIELDS
							+ """
									  and exists (
									    select 1 from (
									      select weighted.id, trunc(weighted.required) as whole,
									        sum(trunc(weighted.required)) over () as allocated,
									        row_number() over (order by weighted.required-trunc(weighted.required) desc,
									          (substring(weighted.id::text,1,1)>='8') desc,
									          substring(weighted.id::text,1,18),
									          (substring(weighted.id::text,20,1)>='8') desc,
									          substring(weighted.id::text,20)) as remainder_rank
									      from (
									        select m.id,case when c.total_value=0 then 0
									          else round(c.required_deposit*p.total/c.total_value,24) end as required
									        from meals m join meal_prices p on p.meal_id=m.id where m.order_id=c.order_id
									      ) weighted
									    ) obligation
									    where obligation.whole+case when obligation.remainder_rank<=c.required_deposit-obligation.allocated
									      then 1 else 0 end > (
									        select coalesce(sum(case when t.type='PAYMENT' then a.amount else -a.amount end),0)
									        from payment_allocations a join payment_transactions t on t.id=a.transaction_id
									        where a.meal_id=obligation.id and t.status='SUCCEEDED'
									      )
									  )
									"""),
			Map.entry(PENDING_ADDENDA,
					"""
							  select a.id,a.number code,o.id order_id,a.meal_id,c.id contract_id,v.reason label,m.starts_at due_at
							  from addenda a join addendum_versions v on v.addendum_id=a.id join contracts c on c.id=a.contract_id
							  join orders o on o.id=c.order_id join meals m on m.id=a.meal_id cross join bounds b
							  where a.status in ('PENDING','AWAITING_EXTRA_DEPOSIT') and m.starts_at>=b.lo and m.starts_at<b.hi
							"""),
			Map.entry(MEALS_AWAITING_SETTLEMENT, MEAL_FIELDS + """
					  and m.status in ('AWAITING_SETTLEMENT','CANCELLED')
					  and not exists(select 1 from meal_settlements s where s.meal_id=m.id and s.status='CLOSED')
					"""),
			Map.entry(REFUNDS_DUE,
					"""
							  select f.meal_id id,o.code,o.id order_id,f.meal_id,f.contract_id,f.customer_name label,m.starts_at due_at
							  from refund_balances f join contracts c on c.id=f.contract_id join orders o on o.id=c.order_id
							  join meals m on m.id=f.meal_id cross join bounds b
							  where f.outstanding_refund>0 and m.starts_at>=b.lo and m.starts_at<b.hi
							"""),
			Map.entry(INVENTORY_AWAITING_CLOSE,
					"""
							  select p.id,p.month::text code,null::uuid order_id,null::uuid meal_id,null::uuid contract_id,
							    'Chờ chốt kiểm kê'::text label,(p.month::timestamp at time zone 'Asia/Ho_Chi_Minh') due_at
							  from inventory_periods p cross join bounds b where p.status='AWAITING_CLOSE'
							    and p.month>=date_trunc('month',b.lo at time zone 'Asia/Ho_Chi_Minh')::date
							    and p.month<=date_trunc('month',(b.hi-interval '1 microsecond') at time zone 'Asia/Ho_Chi_Minh')::date
							"""),
			Map.entry(MEALS_AWAITING_ISSUE,
					MEAL_FIELDS
							+ """
									  and m.status in ('CONFIRMED','PREPARING') and c.status='ACTIVE'
									  and exists(select 1 from equipment_reservations r where r.meal_id=m.id and r.status='CONFIRMED' and r.quantity>0)
									  and not exists(select 1 from equipment_issues i where i.meal_id=m.id and i.status in ('ISSUED','COUNTED'))
									"""),
			Map.entry(MEALS_AWAITING_COUNT, MEAL_FIELDS + """
					  and m.status in ('AWAITING_COUNT','CANCELLED')
					  and exists(select 1 from equipment_issues i where i.meal_id=m.id and i.status='ISSUED')
					"""),
			Map.entry(EQUIPMENT_BELOW_MINIMUM,
					"""
							  select t.id,t.name code,null::uuid order_id,null::uuid meal_id,null::uuid contract_id,
							    t.name label,null::timestamptz due_at from equipment_types t where t.active and t.ready<t.minimum
							"""),
			Map.entry(MEALS_BELOW_SUGGESTED_STAFFING,
					MEAL_FIELDS
							+ """
									  and m.status in ('CONFIRMED','PREPARING') and c.status='ACTIVE' and (
									    (select count(*) from staff_assignments a where a.meal_id=m.id and a.status<>'CANCELLED' and a.position='SERVER')
									      <ceil(m.setup_tables::numeric/?)
									    or (select count(*) from staff_assignments a where a.meal_id=m.id and a.status<>'CANCELLED' and a.position='COOK')
									      <greatest(?::integer,ceil(m.serving_tables::numeric/?))
									    or (select count(*) from staff_assignments a where a.meal_id=m.id and a.status<>'CANCELLED' and a.position='DRIVER')
									      <ceil(m.setup_tables::numeric/10)*?)
									"""),
			Map.entry(UNPROCESSED_PRICE_PROPOSALS,
					"""
							  select p.id,p.month::text code,null::uuid order_id,null::uuid meal_id,null::uuid contract_id,
							    'Đề xuất giá chưa xử lý'::text label,p.calculation_at due_at from price_proposal_batches p cross join bounds b
							  where p.status='OPEN' and p.calculation_at>=b.lo and p.calculation_at<b.hi
							"""));

	private final SettingsService settings;

	public DashboardSources(SettingsService settings) {
		this.settings = settings;
	}


	public Source source(DashboardBlock block, ReportAccess.Range range, OffsetDateTime now) {
		String prefix = "with bounds as (select ?::timestamptz lo,?::timestamptz hi,?::timestamptz now) ";
		String sql = QUERIES.get(block);
		var args = new ArrayList<Object>(List.of(range.from(), range.to(), now));
		if (block == REFUNDS_DUE) {
			prefix = RefundBalances.BALANCES.stripTrailing()
					+ ", bounds as (select ?::timestamptz lo,?::timestamptz hi,?::timestamptz now) ";
		}
		if (block == MEALS_BELOW_SUGGESTED_STAFFING) {
			var policy = settings.currentSnapshot().values();
			args.add(policy.setupTablesPerServer());
			args.add(policy.minimumCooks());
			args.add(policy.servingTablesPerCook());
			args.add(policy.driversPerTenTables());
		}
		return new Source(prefix, sql, args);
	}

	public record Source(String prefix, String query, List<Object> parameters) {
	}
}
