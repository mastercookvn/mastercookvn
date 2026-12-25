package mastercookvn.mastercookvn.payments;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class PaymentReceiptRequests {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public PaymentReceiptRequests(JdbcTemplate jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}


	public UUID claim(UUID actor, UUID key, UUID contract, PaymentDtos.ManualPaymentInput request) {
		if (key == null) {
			throw new PaymentValidationException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		var fingerprint = digest(contract + ":" + json.writeValueAsString(request));
		jdbc.update("""
				insert into manual_payment_requests(actor_id,request_key,contract_id,fingerprint)
				values (?,?,?,?) on conflict (actor_id,request_key) do nothing
				""", actor, key, contract, fingerprint);
		var row = jdbc.queryForMap("""
				select fingerprint,transaction_id from manual_payment_requests
				where actor_id = ? and request_key = ? for update
				""", actor, key);
		if (!fingerprint.equals(row.get("fingerprint"))) {
			throw new PaymentConflictException(
					"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
		}
		return (UUID) row.get("transaction_id");
	}


	public void complete(UUID actor, UUID key, UUID transaction) {
		jdbc.update("update manual_payment_requests set transaction_id = ? where actor_id = ? and request_key = ?",
				transaction, actor, key);
	}


	private static String digest(String value) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}
}
