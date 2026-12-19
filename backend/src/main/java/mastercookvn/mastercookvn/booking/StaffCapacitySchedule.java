package mastercookvn.mastercookvn.booking;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.StaffPosition;

final class StaffCapacitySchedule {
	private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

	private final List<Person> people;

	private final List<Task> mandatory;

	private final List<Task> requested;

	private final Limits limits;

	private Map<Key, Integer> best = Map.of();

	private int bestCount = -1;

	private List<Person> bestPeople = List.of();

	StaffCapacitySchedule(List<Person> people, List<Task> mandatory, List<Task> requested, Limits limits) {
		this.people = people;
		this.mandatory = mandatory;
		this.requested = requested;
		this.limits = limits;
	}


	Map<Key, Integer> solve() {
		placeMandatory(0);
		return best;
	}


	int available(Task task) {
		int available = 0;
		for (Person person : bestPeople) {
			var otherTasks = person.tasks().stream().filter(item -> !item.meal().equals(task.meal())).toList();
			var candidate = new Person(person.id(), person.position(), person.active(), new ArrayList<>(otherTasks));
			if (fits(candidate, task)) {
				available++;
			}
		}
		return available;
	}


	private void placeMandatory(int index) {
		if (bestCount == requested.size()) {
			return;
		}
		if (index == mandatory.size()) {
			placeRequested(0, 0, new HashMap<>());
			return;
		}
		Task task = mandatory.get(index);
		var seen = new java.util.HashSet<List<Task>>();
		for (Person person : people) {
			if (fits(person, task) && seen.add(List.copyOf(person.tasks()))) {
				person.tasks().add(task);
				placeMandatory(index + 1);
				person.tasks().removeLast();
			}
		}
	}


	private void placeRequested(int index, int count, Map<Key, Integer> placed) {
		if (count + requested.size() - index <= bestCount) {
			return;
		}
		if (index == requested.size()) {
			bestCount = count;
			best = Map.copyOf(placed);
			bestPeople = people.stream().map(person -> new Person(person.id(), person.position(), person.active(),
					new ArrayList<>(person.tasks()))).toList();
			return;
		}
		Task task = requested.get(index);
		Key key = new Key(task.meal(), task.position());
		var seen = new java.util.HashSet<List<Task>>();
		for (Person person : people) {
			if (fits(person, task) && seen.add(List.copyOf(person.tasks()))) {
				person.tasks().add(task);
				placed.merge(key, 1, Integer::sum);
				placeRequested(index + 1, count + 1, placed);
				placed.compute(key, (ignored, value) -> value == 1 ? null : value - 1);
				person.tasks().removeLast();
			}
		}
		placeRequested(index + 1, count, placed);
	}


	private boolean fits(Person person, Task task) {
		if (!person.active() || person.position() != task.position()) {
			return false;
		}
		for (Task existing : person.tasks()) {
			Duration gap = task.start().isBefore(existing.start())
					? Duration.between(task.end(), existing.start())
					: Duration.between(existing.end(), task.start());
			if (gap.compareTo(Duration.ofHours(limits.restHours())) < 0) {
				return false;
			}
		}
		return withinDailyHours(person.tasks(), task);
	}


	private boolean withinDailyHours(List<Task> existing, Task task) {
		LocalDate first = task.start().atZoneSameInstant(VIETNAM).toLocalDate();
		LocalDate last = task.end().atZoneSameInstant(VIETNAM).toLocalDate();
		for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
			Duration total = onDay(task, day);
			for (Task item : existing) {
				total = total.plus(onDay(item, day));
			}
			if (total.compareTo(Duration.ofHours(limits.dailyHours())) > 0) {
				return false;
			}
		}
		return true;
	}


	private static Duration onDay(Task task, LocalDate day) {
		OffsetDateTime from = day.atStartOfDay(VIETNAM).toOffsetDateTime();
		OffsetDateTime to = day.plusDays(1).atStartOfDay(VIETNAM).toOffsetDateTime();
		OffsetDateTime start = task.start().isAfter(from) ? task.start() : from;
		OffsetDateTime end = task.end().isBefore(to) ? task.end() : to;
		return end.isAfter(start) ? Duration.between(start, end) : Duration.ZERO;
	}

	record Limits(int dailyHours, int restHours) {
	}

	record Key(UUID meal, StaffPosition position) {
	}

	record Task(UUID meal, StaffPosition position, OffsetDateTime start, OffsetDateTime end) {
	}

	record Person(UUID id, StaffPosition position, boolean active, List<Task> tasks) {
		Person(UUID id, StaffPosition position, boolean active) {
			this(id, position, active, new ArrayList<>());
		}
	}
}
