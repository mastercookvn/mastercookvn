package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.StaffPosition;
import mastercookvn.mastercookvn.booking.StaffCapacitySchedule.*;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class StaffCapacity {
	private final JdbcTemplate jdbc;

	public StaffCapacity(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	Map<UUID, List<BookingDtos.StaffAvailability>> evaluate(List<Meal> meals, BusinessSettingsInput policy,
			OffsetDateTime now) {
		var people = people();
		var assigned = assignments(people);
		var limits = people.stream().filter(Person::active)
				.collect(Collectors.toMap(Person::position, person -> 1, Math::addExact));
		var coverage = new Coverage(assigned, limits);
		var ids = meals.stream().map(Meal::getId).collect(Collectors.toSet());
		var mandatory = new ArrayList<Task>();
		jdbc.query("""
				select meal_id, position, quantity, starts_at, ends_at from staff_capacity_reservations
				where status = 'CONFIRMED' or (status = 'TEMPORARY' and temporary_expires_at > ?)
				""", row -> {
			UUID meal = row.getObject("meal_id", UUID.class);
			if (!ids.contains(meal)) {
				addTasks(mandatory,
						new Task(meal, StaffPosition.valueOf(row.getString("position")),
								row.getObject("starts_at", OffsetDateTime.class),
								row.getObject("ends_at", OffsetDateTime.class)),
						row.getInt("quantity"), coverage);
			}
		}, now);
		var requested = new ArrayList<Task>();
		for (Meal meal : meals) {
			meal.getPlannedStaffByPosition()
					.forEach((position, quantity) -> addTasks(requested,
							new Task(meal.getId(), StaffPosition.valueOf(position.name()),
									meal.getStartsAt().minusHours(policy.staffArrivalBeforeHours()), meal.getEndsAt()),
							quantity, coverage));
		}
		var schedule = new StaffCapacitySchedule(people, mandatory, requested,
				new Limits(policy.maximumWorkingHoursPerDay(), policy.minimumRestHoursBetweenShifts()));
		var placed = schedule.solve();
		var evaluation = new Evaluation(placed, assigned, schedule, policy);
		return meals.stream().collect(Collectors.toMap(Meal::getId, meal -> Arrays.stream(StaffPosition.values())
				.map(position -> view(meal, position, evaluation)).toList()));
	}


	private List<Person> people() {
		return jdbc.query("select id, position, status from staff order by id",
				(row, index) -> new Person(row.getObject("id", UUID.class),
						StaffPosition.valueOf(row.getString("position")), "ACTIVE".equals(row.getString("status"))));
	}


	private Map<Key, List<Task>> assignments(List<Person> people) {
		Map<UUID, Person> byId = people.stream().collect(Collectors.toMap(Person::id, person -> person));
		Map<Key, List<Task>> assigned = new HashMap<>();
		jdbc.query("""
				select meal_id, staff_id, position, starts_at, ends_at from staff_assignments
				where status <> 'CANCELLED' order by starts_at, id
				""", row -> {
			var task = new Task(row.getObject("meal_id", UUID.class), StaffPosition.valueOf(row.getString("position")),
					row.getObject("starts_at", OffsetDateTime.class), row.getObject("ends_at", OffsetDateTime.class));
			byId.get(row.getObject("staff_id", UUID.class)).tasks().add(task);
			assigned.computeIfAbsent(new Key(task.meal(), task.position()), ignored -> new ArrayList<>()).add(task);
		});
		return assigned;
	}


	private static void addTasks(List<Task> tasks, Task task, int quantity, Coverage coverage) {
		int covered = covered(task, coverage.assigned());
		int witnessLimit = Math.addExact(coverage.rosterSize().getOrDefault(task.position(), 0), 1);
		int count = Math.min(Math.max(0, quantity - covered), witnessLimit);
		for (int index = 0; index < count; index++) {
			tasks.add(task);
		}
	}

	private record Coverage(Map<Key, List<Task>> assigned, Map<StaffPosition, Integer> rosterSize) {
	}


	private static int covered(Task task, Map<Key, List<Task>> assigned) {
		return (int) assigned.getOrDefault(new Key(task.meal(), task.position()), List.of()).stream()
				.filter(item -> !item.start().isAfter(task.start()) && !item.end().isBefore(task.end())).count();
	}


	private static BookingDtos.StaffAvailability view(Meal meal, StaffPosition position, Evaluation evaluation) {
		var policy = evaluation.policy();
		int planned = meal.getPlannedStaffByPosition().getOrDefault(
				mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition.valueOf(position.name()), 0);
		Task task = new Task(meal.getId(), position, meal.getStartsAt().minusHours(policy.staffArrivalBeforeHours()),
				meal.getEndsAt());
		int accepted = evaluation.placed().getOrDefault(new Key(meal.getId(), position), 0)
				+ covered(task, evaluation.assigned());
		int available = evaluation.schedule().available(task);
		return BookingDtos.StaffAvailability.builder().position(position).suggested(suggested(meal, position, policy))
				.planned(planned).available(available).shortage(Math.max(0, planned - accepted)).build();
	}

	private record Evaluation(Map<Key, Integer> placed, Map<Key, List<Task>> assigned, StaffCapacitySchedule schedule,
			BusinessSettingsInput policy) {
	}

	private static int suggested(Meal meal, StaffPosition position, BusinessSettingsInput policy) {
		return switch (position) {
			case SERVER -> (int) Math.ceilDiv(meal.getSetupTables(), policy.setupTablesPerServer());
			case COOK -> Math.max(policy.minimumCooks(),
					(int) Math.ceilDiv(meal.getServingTables(), policy.servingTablesPerCook()));
			case DRIVER ->
				Math.multiplyExact(policy.driversPerTenTables(), (int) Math.ceilDiv(meal.getSetupTables(), 10));
			case COUNTER -> 0;
		};
	}
}
