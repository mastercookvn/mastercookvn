package mastercookvn.mastercookvn.booking;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class StaffCommitments {
	private final EntityManager entities;

	private final StaffCapacity capacity;

	private final BusinessClock clock;

	private final JdbcTemplate jdbc;

	public StaffCommitments(EntityManager entities, StaffCapacity capacity, BusinessClock clock, JdbcTemplate jdbc) {
		this.entities = entities;
		this.capacity = capacity;
		this.clock = clock;
		this.jdbc = jdbc;
	}


	public void requireAvailable(BusinessSettingsInput policy) {
		var meals = new ArrayList<Meal>();
		var ids = jdbc.queryForList("""
				select distinct meal_id from staff_capacity_reservations
				where status = 'CONFIRMED' or (status = 'TEMPORARY' and temporary_expires_at > ?)
				""", UUID.class, clock.now());
		for (var id : ids) {
			var meal = entities.find(Meal.class, id);
			entities.refresh(meal);
			meals.add(meal);
		}
		boolean insufficient = capacity.evaluate(meals, policy, clock.now()).values().stream()
				.flatMap(Collection::stream).anyMatch(position -> position.shortage() > 0);
		if (insufficient) {
			throw new BookingConflictException("Phân công làm thiếu nhân sự đã giữ cho bữa khác.");
		}
	}
}
