package mastercookvn.mastercookvn.payments;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlinePaymentRequestRepository {
	private final JdbcTemplate jdbc;

	public OnlinePaymentRequestRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public Optional<OnlinePaymentRequest> find(UUID actor, UUID key) {
		return select("actor_id = ? and request_key = ?", actor, key);
	}


	public Optional<OnlinePaymentRequest> find(UUID id) {
		return select("id = ?", id);
	}


	public Optional<OnlinePaymentRequest> find(String code) {
		return select("provider_code = ?", code);
	}


	private Optional<OnlinePaymentRequest> select(String predicate, Object... values) {
		return jdbc.query("select * from online_payment_requests where " + predicate,
				(row, index) -> new OnlinePaymentRequest(row.getObject("id", UUID.class),
						row.getObject("actor_id", UUID.class), row.getObject("contract_id", UUID.class),
						row.getObject("request_key", UUID.class), row.getString("fingerprint"),
						row.getBigDecimal("amount"), row.getString("provider_code"), row.getString("qr_payload"),
						row.getObject("expires_at", OffsetDateTime.class), row.getObject("transaction_id", UUID.class)),
				values).stream().findFirst();
	}


	public void save(OnlinePaymentRequest request, List<AllocationInput> allocations) {
		jdbc.update("""
				insert into online_payment_requests(id,actor_id,contract_id,request_key,fingerprint,
				amount,provider_code,qr_payload,expires_at) values (?,?,?,?,?,?,?,?,?)
				""", request.id(), request.actor(), request.contract(), request.key(), request.fingerprint(),
				request.amount(), request.code(), request.qrPayload(), request.expiresAt());
		for (var allocation : allocations) {
			jdbc.update("insert into online_payment_allocations(request_id,meal_id,amount) values (?,?,?)",
					request.id(), allocation.mealId(), allocation.amount());
		}
	}


	public List<AllocationInput> allocations(UUID id) {
		return jdbc.query("select meal_id,amount from online_payment_allocations where request_id = ? order by meal_id",
				(row, index) -> new AllocationInput(row.getObject(1, UUID.class), row.getBigDecimal(2)), id);
	}


	public void complete(UUID id, UUID transaction) {
		jdbc.update("update online_payment_requests set transaction_id = coalesce(transaction_id,?) where id = ?",
				transaction, id);
	}
}
