package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import mastercookvn.mastercookvn.api.ApiTypes.StaffPosition;

class StaffCapacityScheduleTest {
	private static final StaffCapacitySchedule.Limits LIMITS = new StaffCapacitySchedule.Limits(12, 8);

	private static final OffsetDateTime EVENT_START = OffsetDateTime.parse("2027-01-02T17:30:00+07:00");

	private static final OffsetDateTime EVENT_END = EVENT_START.plusHours(3);

	private static final OffsetDateTime STAFF_START = EVENT_START.minusHours(3);

	private static final OffsetDateTime HOLD_START = OffsetDateTime.parse("2026-12-31T05:30:00+07:00");

	private static final OffsetDateTime HOLD_END = HOLD_START.plusHours(6);

	@Test
	void overlappingDemandLargerThanRosterFinishesQuicklyWithMaximumPlacement() {
		List<StaffCapacitySchedule.Person> people = new ArrayList<>();
		addPeople(people, StaffPosition.SERVER, 10);
		addPeople(people, StaffPosition.COOK, 6);
		addPeople(people, StaffPosition.DRIVER, 6);
		addPeople(people, StaffPosition.COUNTER, 2);

		List<StaffCapacitySchedule.Task> mandatory = new ArrayList<>();
		addTasks(mandatory, StaffPosition.SERVER, 4, HOLD_START, HOLD_END);
		addTasks(mandatory, StaffPosition.COOK, 2, HOLD_START, HOLD_END);
		addTasks(mandatory, StaffPosition.DRIVER, 1, HOLD_START, HOLD_END);
		addTasks(mandatory, StaffPosition.COUNTER, 1, HOLD_START, HOLD_END);

		UUID firstMeal = UUID.randomUUID();
		UUID secondMeal = UUID.randomUUID();
		List<StaffCapacitySchedule.Task> requested = new ArrayList<>();
		addTasks(requested, firstMeal, StaffPosition.SERVER, 4, STAFF_START, EVENT_END);
		addTasks(requested, firstMeal, StaffPosition.COOK, 3, STAFF_START, EVENT_END);
		addTasks(requested, firstMeal, StaffPosition.DRIVER, 7, STAFF_START, EVENT_END);
		addTasks(requested, firstMeal, StaffPosition.COUNTER, 3, STAFF_START, EVENT_END);
		addTasks(requested, secondMeal, StaffPosition.SERVER, 2, STAFF_START, EVENT_END);
		addTasks(requested, secondMeal, StaffPosition.COOK, 2, STAFF_START, EVENT_END);
		addTasks(requested, secondMeal, StaffPosition.DRIVER, 4, STAFF_START, EVENT_END);
		addTasks(requested, secondMeal, StaffPosition.COUNTER, 3, STAFF_START, EVENT_END);

		var schedule = new StaffCapacitySchedule(people, mandatory, requested, LIMITS);
		Map<StaffCapacitySchedule.Key, Integer> placed = assertTimeoutPreemptively(Duration.ofSeconds(2),
				schedule::solve);

		assertThat(placed.values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(19);
		assertThat(placed.entrySet().stream().filter(entry -> entry.getKey().position() == StaffPosition.SERVER)
				.mapToInt(Map.Entry::getValue).sum()).isEqualTo(6);
		assertThat(placed.entrySet().stream().filter(entry -> entry.getKey().position() == StaffPosition.COOK)
				.mapToInt(Map.Entry::getValue).sum()).isEqualTo(5);
		assertThat(placed.entrySet().stream().filter(entry -> entry.getKey().position() == StaffPosition.DRIVER)
				.mapToInt(Map.Entry::getValue).sum()).isEqualTo(6);
		assertThat(placed.entrySet().stream().filter(entry -> entry.getKey().position() == StaffPosition.COUNTER)
				.mapToInt(Map.Entry::getValue).sum()).isEqualTo(2);
	}


	@Test
	void unavailableMandatoryTaskClearsAllPlacements() {
		List<StaffCapacitySchedule.Person> people = new ArrayList<>();
		addPeople(people, StaffPosition.COOK, 1);
		List<StaffCapacitySchedule.Task> mandatory = new ArrayList<>();
		addTasks(mandatory, UUID.randomUUID(), StaffPosition.COOK, 2, HOLD_START, HOLD_END);
		List<StaffCapacitySchedule.Task> requested = new ArrayList<>();
		addTasks(requested, UUID.randomUUID(), StaffPosition.COOK, 1, STAFF_START, EVENT_END);

		var schedule = new StaffCapacitySchedule(people, mandatory, requested, LIMITS);

		assertThat(schedule.solve()).isEmpty();
		assertThat(schedule.available(
				new StaffCapacitySchedule.Task(UUID.randomUUID(), StaffPosition.COOK, STAFF_START, EVENT_END)))
				.isZero();
	}


	private static void addPeople(List<StaffCapacitySchedule.Person> people, StaffPosition position, int count) {
		for (int index = 0; index < count; index++) {
			people.add(new StaffCapacitySchedule.Person(UUID.randomUUID(), position, true));
		}
	}


	private static void addTasks(List<StaffCapacitySchedule.Task> tasks, StaffPosition position, int count,
			OffsetDateTime start, OffsetDateTime end) {
		for (int index = 0; index < count; index++) {
			tasks.add(new StaffCapacitySchedule.Task(UUID.randomUUID(), position, start, end));
		}
	}


	private static void addTasks(List<StaffCapacitySchedule.Task> tasks, UUID meal, StaffPosition position, int count,
			OffsetDateTime start, OffsetDateTime end) {
		for (int index = 0; index < count; index++) {
			tasks.add(new StaffCapacitySchedule.Task(meal, position, start, end));
		}
	}
}
