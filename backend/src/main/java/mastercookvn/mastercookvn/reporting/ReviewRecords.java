package mastercookvn.mastercookvn.reporting;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class ReviewRecords {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final JsonMapper json;

	public ReviewRecords(JdbcTemplate jdbc, BusinessClock clock, JsonMapper json) {
		this.jdbc = jdbc;
		this.clock = clock;
		this.json = json;
	}


	public UUID claim(UUID actor, UUID key, UUID meal, ReviewInput input) {
		if (key == null) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_REVIEW",
					"Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		String hash = fingerprint(meal + ":" + json.writeValueAsString(input));
		jdbc.update("""
				insert into review_requests(actor_id,request_key,meal_id,fingerprint) values (?,?,?,?)
				on conflict(actor_id,request_key) do nothing
				""", actor, key, meal, hash);
		return jdbc.queryForObject("""
				select fingerprint,review_id from review_requests where actor_id = ? and request_key = ? for update
				""", (row, index) -> {
			if (!hash.equals(row.getString("fingerprint"))) {
				throw new ApplicationException(Kind.CONFLICT, "REVIEW_REPLAY_CONFLICT",
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			return row.getObject("review_id", UUID.class);
		}, actor, key);
	}


	public ReviewView insert(Meal meal, UUID actor, UUID key, ReviewInput input) {
		UUID id = UUID.randomUUID();
		var now = clock.now();
		String comment = input.comment() == null || input.comment().isBlank() ? null : input.comment().strip();
		jdbc.update("""
				insert into reviews(id,meal_id,customer_id,rating,comment,entered_by_id,entered_at)
				values (?,?,?,?,?,?,?)
				""", id, meal.getId(), meal.getOrder().getCustomer().getId(), input.rating(), comment, actor, now);
		jdbc.update("update review_requests set review_id = ? where actor_id = ? and request_key = ?", id, actor, key);
		return byId(id);
	}


	public Optional<ReviewView> forMeal(UUID meal) {
		return jdbc.query("select * from reviews where meal_id = ?",
				(row, index) -> new ReviewView(row.getObject("id", UUID.class), meal,
						row.getObject("customer_id", UUID.class), row.getInt("rating"), row.getString("comment"),
						row.getObject("entered_by_id", UUID.class), row.getObject("entered_at", OffsetDateTime.class)),
				meal).stream().findFirst();
	}


	public ReviewView byId(UUID id) {
		UUID meal = jdbc.queryForObject("select meal_id from reviews where id = ?", UUID.class, id);
		return forMeal(meal).orElseThrow(ReviewContext::missing);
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
