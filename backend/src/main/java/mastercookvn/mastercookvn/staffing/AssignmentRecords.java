package mastercookvn.mastercookvn.staffing;

import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class AssignmentRecords {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	private final BusinessClock clock;

	public AssignmentRecords(JdbcTemplate jdbc, JsonMapper json, BusinessClock clock) {
		this.jdbc = jdbc;
		this.json = json;
		this.clock = clock;
	}


	public UUID replay(UUID actor, UUID key, UUID meal, AssignmentInput input) {
		if (key == null) {
			throw new BookingConflictException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		String fingerprint = fingerprint(meal + ":" + json.writeValueAsString(input));
		jdbc.update("""
				insert into staff_assignment_commands(actor_id,request_key,fingerprint) values (?,?,?)
				on conflict(actor_id,request_key) do nothing
				""", actor, key, fingerprint);
		return jdbc.queryForObject("""
				select fingerprint,assignment_id from staff_assignment_commands
				where actor_id = ? and request_key = ? for update
				""", (row, index) -> {
			if (!fingerprint.equals(row.getString("fingerprint"))) {
				throw new BookingConflictException(
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			return row.getObject("assignment_id", UUID.class);
		}, actor, key);
	}


	public void complete(UUID actor, UUID key, UUID assignment) {
		jdbc.update("update staff_assignment_commands set assignment_id = ? where actor_id = ? and request_key = ?",
				assignment, actor, key);
	}


	public void audit(StaffAssignment assignment, UUID actor, String action) {
		jdbc.update("""
				insert into staff_assignment_audit(assignment_id,updated_by_id,updated_at) values (?,?,?)
				on conflict(assignment_id) do update set updated_by_id = excluded.updated_by_id,
				updated_at = excluded.updated_at
				""", assignment.getId(), actor, clock.now());
		if ("CANCEL".equals(action)) {
			jdbc.update("""
					update staff_assignment_audit set cancelled_by_id = ?, cancelled_at = ?
					where assignment_id = ? and cancelled_at is null
					""", actor, clock.now(), assignment.getId());
		}
		jdbc.update("""
				insert into staff_assignment_events(id,assignment_id,action,recorded_by_id,recorded_at,content_snapshot)
				values (?,?,?,?,?,?)
				""", UUID.randomUUID(), assignment.getId(), action, actor, clock.now(),
				json.writeValueAsString(view(assignment)));
	}


	public static AssignmentView view(StaffAssignment value) {
		return new AssignmentView(value.getId(), value.getMeal().getId(), value.getStaff().getId(),
				value.getStaff().getName(),
				mastercookvn.mastercookvn.api.ApiTypes.StaffPosition.valueOf(value.getPosition().name()),
				value.getTask(), value.getStartsAt().withOffsetSameInstant(java.time.ZoneOffset.UTC),
				value.getEndsAt().withOffsetSameInstant(java.time.ZoneOffset.UTC),
				"CANCELLED".equals(value.getStatus()), value.getAssignedBy().getId());
	}


	private static String fingerprint(String value) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}
}
