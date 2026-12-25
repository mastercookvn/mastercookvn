package mastercookvn.mastercookvn.staffing;

import java.time.ZoneOffset;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.staffing.StaffingDtos.MealProgressView;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class MealProgressRecords {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final JsonMapper json;

	private final EntityManager entities;

	public MealProgressRecords(JdbcTemplate jdbc, BusinessClock clock, JsonMapper json, EntityManager entities) {
		this.jdbc = jdbc;
		this.clock = clock;
		this.json = json;
		this.entities = entities;
	}


	public UUID order(UUID meal) {
		return jdbc.query("select order_id from meals where id = ?",
				(row, index) -> row.getObject("order_id", UUID.class), meal).stream().findFirst()
				.orElseThrow(BookingNotFoundException::new);
	}


	public MealProgressView advance(Command command) {
		var replay = jdbc.queryForList("select * from meal_progress_commands where actor_id = ? and request_key = ?",
				command.actor(), command.key());
		if (!replay.isEmpty()) {
			var original = replay.getFirst();
			if (!command.meal().equals(original.get("meal_id"))
					|| !command.action().name().equals(original.get("action"))) {
				throw new BookingConflictException(
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			return json.readValue((String) original.get("content_snapshot"), MealProgressView.class);
		}
		String state = jdbc.query("""
				select m.status from meals m join contracts c on c.order_id = m.order_id
				where m.id = ? and c.status = 'ACTIVE'
				""", (row, index) -> row.getString("status"), command.meal()).stream().findFirst().orElse(null);
		if (state == null) {
			throw new BookingConflictException("Hợp đồng chưa hiệu lực.");
		}
		var previous = MealStatus.valueOf(state);
		var next = next(previous, command);
		var now = clock.now().withOffsetSameInstant(ZoneOffset.UTC);
		var meal = entities.find(Meal.class, command.meal());
		meal.setStatus(next);
		meal.setStatusUpdatedBy(entities.getReference(Account.class, command.actor()));
		meal.setStatusUpdatedAt(now);
		entities.flush();
		jdbc.update(
				"""
						insert into meal_progress_events(id,meal_id,action,previous_status,next_status,recorded_by_id,recorded_at)
						values (?,?,?,?,?,?,?)
						""",
				UUID.randomUUID(), command.meal(), command.action().name(), previous.name(), next.name(),
				command.actor(), now);
		var view = new MealProgressView(command.meal(), ApiTypes.MealStatus.valueOf(next.name()), command.actor(), now);
		jdbc.update("""
				insert into meal_progress_commands(actor_id,request_key,meal_id,action,content_snapshot)
				values (?,?,?,?,?)
				""", command.actor(), command.key(), command.meal(), command.action().name(),
				json.writeValueAsString(view));
		return view;
	}


	private MealStatus next(MealStatus previous, Command command) {
		MealStatus expected = switch (command.action()) {
			case START_PREPARATION -> MealStatus.CONFIRMED;
			case START_SERVICE -> MealStatus.PREPARING;
			case FINISH_SERVICE -> MealStatus.SERVING;
		};
		if (previous != expected) {
			throw new BookingConflictException("Không được nhảy bước hoặc lùi trạng thái phục vụ.");
		}
		return switch (command.action()) {
			case START_PREPARATION -> MealStatus.PREPARING;
			case START_SERVICE -> MealStatus.SERVING;
			case FINISH_SERVICE -> finished(command.meal());
		};
	}


	private MealStatus finished(UUID meal) {
		boolean issued = Boolean.TRUE.equals(jdbc.queryForObject("""
				select exists(select 1 from equipment_issues where meal_id = ? and status in ('ISSUED','COUNTED'))
				""", Boolean.class, meal));
		return issued ? MealStatus.AWAITING_COUNT : MealStatus.AWAITING_SETTLEMENT;
	}

	public record Command(UUID actor, UUID key, UUID meal, ApiTypes.MealProgress action) {
	}
}
