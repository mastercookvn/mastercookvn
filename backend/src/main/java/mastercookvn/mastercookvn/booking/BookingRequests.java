package mastercookvn.mastercookvn.booking;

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
public class BookingRequests {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public BookingRequests(JdbcTemplate jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}


	public UUID claim(UUID actor, UUID key, Object payload) {
		if (key == null) {
			throw new InvalidBookingException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		String digest = digest(payload);
		jdbc.update("""
				insert into booking_requests(actor_id, request_key, fingerprint)
				values (?, ?, ?) on conflict (actor_id, request_key) do nothing
				""", actor, key, digest);
		return jdbc.queryForObject("""
				select fingerprint, order_id from booking_requests
				where actor_id = ? and request_key = ? for update
				""", (row, index) -> {
			if (!digest.equals(row.getString("fingerprint"))) {
				throw new BookingConflictException(
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			return row.getObject("order_id", UUID.class);
		}, actor, key);
	}


	public void complete(UUID actor, UUID key, UUID orderId) {
		jdbc.update("update booking_requests set order_id = ? where actor_id = ? and request_key = ?", orderId, actor,
				key);
	}


	private String digest(Object payload) {
		try {
			var bytes = (payload.getClass().getSimpleName() + ":" + json.writeValueAsString(payload))
					.getBytes(StandardCharsets.UTF_8);
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}
}
