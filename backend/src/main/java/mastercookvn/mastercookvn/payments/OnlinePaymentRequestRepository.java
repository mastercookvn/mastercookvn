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
				(row, index) -> OnlinePaymentRequest.builder().id(row.getObject("id", UUID.class))
						.actor(row.getObject("actor_id", UUID.class)).contract(row.getObject("contract_id", UUID.class))
						.key(row.getObject("request_key", UUID.class)).fingerprint(row.getString("fingerprint"))
						.amount(row.getBigDecimal("amount")).code(row.getString("provider_code"))
						.qrPayload(row.getString("qr_payload"))
						.expiresAt(row.getObject("expires_at", OffsetDateTime.class))
						.transaction(row.getObject("transaction_id", UUID.class))
						.channel(SePayGatewayDtos.PaymentChannel.valueOf(row.getString("channel"))).build(),
				values).stream().findFirst();
	}


	public void save(OnlinePaymentRequest request, List<AllocationInput> allocations) {
		jdbc.update("""
				insert into online_payment_requests(id,actor_id,contract_id,request_key,fingerprint,
				amount,provider_code,qr_payload,expires_at,channel) values (?,?,?,?,?,?,?,?,?,?)
				""", request.id(), request.actor(), request.contract(), request.key(), request.fingerprint(),
				request.amount(), request.code(), request.qrPayload(), request.expiresAt(), request.channel().name());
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


	public void saveGatewayEvent(UUID request, SePayGatewayDtos.VerifiedGatewayPayment event, UUID transaction) {
		jdbc.update("""
				insert into sepay_gateway_events(provider_transaction_id,provider_transaction_code,provider_order_id,
				provider_order_code,request_id,channel,amount,currency,occurred_at,transaction_id)
				values (?,?,?,?,?,'SEPAY_SANDBOX',?,'VND',?,?)
				""", event.transactionId(), event.transactionCode(), event.orderId(), event.orderCode(), request,
				event.amount(), event.occurredAt(), transaction);
	}


	public boolean gatewayReplay(OnlinePaymentRequest request, SePayGatewayDtos.VerifiedGatewayPayment event) {
		var rows = jdbc.query("""
				select * from sepay_gateway_events
				where provider_transaction_id=? or provider_transaction_code=? or provider_order_id=?
				or provider_order_code=? or request_id=?
				""",
				(row, index) -> row.getObject("request_id", UUID.class).equals(request.id())
						&& row.getObject("provider_transaction_id", UUID.class).equals(event.transactionId())
						&& row.getString("provider_transaction_code").equals(event.transactionCode())
						&& row.getObject("provider_order_id", UUID.class).equals(event.orderId())
						&& row.getString("provider_order_code").equals(event.orderCode())
						&& row.getBigDecimal("amount").compareTo(event.amount()) == 0
						&& row.getObject("occurred_at", OffsetDateTime.class).toInstant()
								.equals(event.occurredAt().toInstant()),
				event.transactionId(), event.transactionCode(), event.orderId(), event.orderCode(), request.id());
		if (rows.isEmpty()) {
			return false;
		}
		if (rows.size() != 1 || !rows.getFirst()) {
			throw new PaymentConflictException("Nội dung giao dịch SePay đã ghi nhận không được thay đổi.");
		}
		return true;
	}
}
