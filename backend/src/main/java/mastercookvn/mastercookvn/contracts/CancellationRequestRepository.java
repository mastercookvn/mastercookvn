package mastercookvn.mastercookvn.contracts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import lombok.Builder;
import mastercookvn.mastercookvn.booking.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class CancellationRequestRepository {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public CancellationRequestRepository(JdbcTemplate jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}


	public String fingerprint(Object payload) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(json.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}


	public UUID replay(Command command) {
		if (command.key() == null) {
			throw new BookingConflictException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		jdbc.update("""
				insert into cancellation_commands(actor_id,request_key,kind,fingerprint) values (?,?,?,?)
				on conflict(actor_id,request_key) do nothing
				""", command.actor(), command.key(), command.kind(), command.fingerprint());
		return jdbc.queryForObject(
				"""
						select kind,fingerprint,cancellation_request_id from cancellation_commands where actor_id = ? and request_key = ? for update
						""",
				(row, number) -> {
					if (!command.kind().equals(row.getString(1)) || !command.fingerprint().equals(row.getString(2))) {
						throw new BookingConflictException(
								"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
					}
					return row.getObject(3, UUID.class);
				}, command.actor(), command.key());
	}


	public void link(Command command, UUID request) {
		jdbc.update(
				"update cancellation_commands set cancellation_request_id = ? where actor_id = ? and request_key = ?",
				request, command.actor(), command.key());
	}


	public void save(ContractDtos.CancellationView value) {
		jdbc.update(
				"""
						insert into cancellation_requests(id,order_id,requested_at,expires_at,recorded_by_id,content_version,content_snapshot)
						values (?,?,?,?,?,?,?)
						""",
				value.id(), value.orderId(), value.requestedAt(), value.expiresAt(), value.recordedById(),
				value.contentVersion(), json.writeValueAsString(value));
	}


	public CancellationRequest read(UUID id) {
		return jdbc.query("select * from cancellation_requests where id = ?", (row, index) -> {
			var value = json.readValue(row.getString("content_snapshot"), ContractDtos.CancellationView.class)
					.toBuilder().expiresAt(row.getObject("expires_at", java.time.OffsetDateTime.class)).build();
			var confirmed = row.getObject("confirmed_at", java.time.OffsetDateTime.class);
			return new CancellationRequest(value.toBuilder().confirmed(confirmed != null).build(), confirmed,
					row.getObject("confirmed_by_id", UUID.class));
		}, id).stream().findFirst().orElseThrow(BookingNotFoundException::new);
	}

	@Builder
	public record Command(UUID actor, UUID key, String kind, String fingerprint) {
	}
}
