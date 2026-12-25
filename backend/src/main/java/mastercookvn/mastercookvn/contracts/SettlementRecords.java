package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class SettlementRecords {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final JsonMapper json;

	private final CurrentAccount current;

	public SettlementRecords(JdbcTemplate jdbc, BusinessClock clock, JsonMapper json, CurrentAccount current) {
		this.jdbc = jdbc;
		this.clock = clock;
		this.json = json;
		this.current = current;
	}


	public void save(ContractDtos.SettlementView value) {
		jdbc.update(
				"""
						insert into meal_settlements(id,meal_id,current_value,compensation,post_cancellation_obligation,total_payable)
						values (?,?,?,?,?,?) on conflict(meal_id) do update set current_value = excluded.current_value,
						compensation = excluded.compensation, post_cancellation_obligation = excluded.post_cancellation_obligation,
						total_payable = excluded.total_payable
						""",
				UUID.randomUUID(), value.mealId(), value.currentValue(), value.compensation(),
				value.postCancellationObligation(), value.totalPayable());
	}


	public void transition(ContractDtos.SettlementView value, boolean close, String reason) {
		var actor = actor(value.mealId());
		var now = clock.now().withOffsetSameInstant(java.time.ZoneOffset.UTC);
		jdbc.update("update meal_settlements set status = ?, closed_at = ?, closed_by_id = ? where meal_id = ?",
				close ? "CLOSED" : null, close ? now : null, close ? actor : null, value.mealId());
		jdbc.update("""
				insert into settlement_events(id,meal_id,action,reason,recorded_by_id,recorded_at,content_snapshot)
				values (?,?,?,?,?,?,?)
				""", UUID.randomUUID(), value.mealId(), close ? "CLOSE" : "REOPEN", reason, actor, now,
				json.writeValueAsString(value));
		if (close) {
			jdbc.update("""
					update meals set status = 'COMPLETED', status_updated_by_id = ?, status_updated_at = ?
					where id = ? and status = 'AWAITING_SETTLEMENT'
					""", actor, now, value.mealId());
		}
	}


	public ContractDtos.SettlementView replay(UUID meal, UUID key) {
		if (key == null) {
			throw new BookingConflictException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		return jdbc.query(
				"select meal_id,content_snapshot from settlement_commands where actor_id = ? and request_key = ?",
				(row, index) -> {
					if (!meal.equals(row.getObject("meal_id", UUID.class))) {
						throw new BookingConflictException(
								"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
					}
					return json.readValue(row.getString("content_snapshot"), ContractDtos.SettlementView.class);
				}, current.requireAccountId(), key).stream().findFirst().orElse(null);
	}


	public void remember(UUID key, ContractDtos.SettlementView value) {
		jdbc.update("insert into settlement_commands(actor_id,request_key,meal_id,content_snapshot) values (?,?,?,?)",
				current.requireAccountId(), key, value.mealId(), json.writeValueAsString(value));
	}


	private UUID actor(UUID meal) {
		return current.accountId()
				.orElseGet(() -> jdbc.queryForObject(
						"""
								select coalesce(
								  (select t.recorded_by_id from payment_transactions t join payment_allocations a on a.transaction_id = t.id
								   where a.meal_id = m.id order by t.occurred_at desc,t.id desc limit 1),
								  m.status_updated_by_id,c.issued_by_id,o.created_by_id)
								from meals m join orders o on o.id = m.order_id
								join contracts c on c.order_id = o.id where m.id = ?
								""",
						UUID.class, meal));
	}
}
