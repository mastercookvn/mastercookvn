package mastercookvn.mastercookvn.booking;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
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

	private final Map<StaffPosition, List<Person>> bestPeople = new EnumMap<>(StaffPosition.class);

	private boolean feasible = true;

	StaffCapacitySchedule(List<Person> people, List<Task> mandatory, List<Task> requested, Limits limits) {
		this.people = people;
		this.mandatory = mandatory;
		this.requested = requested;
		this.limits = limits;
	}


	Map<Key, Integer> solve() {
		Map<Key, Integer> placed = new HashMap<>();
		for (StaffPosition position : StaffPosition.values()) {
			List<Person> positionPeople = people.stream().filter(person -> person.position() == position)
					.map(person -> new Person(person.id(), person.position(), person.active(),
							new ArrayList<>(person.tasks())))
					.toList();
			List<Task> positionMandatory = mandatory.stream().filter(task -> task.position() == position).toList();
			List<Task> positionRequested = requested.stream().filter(task -> task.position() == position).toList();
			var search = new Search(positionPeople, positionMandatory, positionRequested, limits);
			var result = search.run();
			if (result == null) {
				feasible = false;
				bestPeople.clear();
				return Map.of();
			}
			result.placed().forEach((key, count) -> placed.merge(key, count, Integer::sum));
			bestPeople.put(position, result.people());
		}
		best = Map.copyOf(placed);
		return best;
	}


	int available(Task task) {
		if (!feasible) {
			return 0;
		}
		int available = 0;
		for (Person person : bestPeople.getOrDefault(task.position(), List.of())) {
			var otherTasks = person.tasks().stream().filter(item -> !item.meal().equals(task.meal())).toList();
			var candidate = new Person(person.id(), person.position(), person.active(), new ArrayList<>(otherTasks));
			if (fits(candidate, task, limits)) {
				available++;
			}
		}
		return available;
	}


	private static boolean fits(Person person, Task task, Limits limits) {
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
		return withinDailyHours(person.tasks(), task, limits.dailyHours());
	}


	private static boolean withinDailyHours(List<Task> existing, Task task, int dailyHours) {
		LocalDate first = task.start().atZoneSameInstant(VIETNAM).toLocalDate();
		LocalDate last = task.end().atZoneSameInstant(VIETNAM).toLocalDate();
		for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
			Duration total = onDay(task, day);
			for (Task item : existing) {
				total = total.plus(onDay(item, day));
			}
			if (total.compareTo(Duration.ofHours(dailyHours)) > 0) {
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

	private record Solution(Map<Key, Integer> placed, List<Person> people) {
	}

	private static final class Search {
		private final List<Person> people;

		private final List<Task> mandatory;

		private final List<Task> requested;

		private final Limits limits;

		private Map<Key, Integer> best = Map.of();

		private int bestCount = -1;

		private List<Person> bestPeople = List.of();

		private Search(List<Person> people, List<Task> mandatory, List<Task> requested, Limits limits) {
			this.people = people;
			this.mandatory = mandatory;
			this.requested = requested;
			this.limits = limits;
		}


		Solution run() {
			placeMandatory(0);
			return bestCount < 0 ? null : new Solution(best, bestPeople);
		}


		private void placeMandatory(int index) {
			if (bestCount == requested.size()) {
				return;
			}
			if (index < mandatory.size()) {
				int remaining = mandatory.size() - index;
				int capacity = 0;
				for (Person person : people) {
					capacity += maxAdditional(person, mandatory, index);
				}
				if (capacity < remaining) {
					return;
				}
			}
			if (index == mandatory.size()) {
				placeRequested(0, 0, new HashMap<>());
				return;
			}
			Task task = mandatory.get(index);
			var seen = new HashSet<List<Task>>();
			for (Person person : people) {
				if (fits(person, task, limits) && seen.add(List.copyOf(person.tasks()))) {
					person.tasks().add(task);
					placeMandatory(index + 1);
					person.tasks().removeLast();
				}
			}
		}


		private void placeRequested(int index, int count, Map<Key, Integer> placed) {
			if (bestCount == requested.size()) {
				return;
			}
			if (count + requested.size() - index <= bestCount) {
				return;
			}
			if (count + upperBound(index) <= bestCount) {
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
			var seen = new HashSet<List<Task>>();
			for (Person person : people) {
				if (fits(person, task, limits) && seen.add(List.copyOf(person.tasks()))) {
					person.tasks().add(task);
					placed.merge(key, 1, Integer::sum);
					placeRequested(index + 1, count + 1, placed);
					placed.compute(key, (ignored, value) -> value == 1 ? null : value - 1);
					person.tasks().removeLast();
				}
			}
			placeRequested(index + 1, count, placed);
		}


		private int upperBound(int index) {
			int remaining = requested.size() - index;
			int capacity = 0;
			for (Person person : people) {
				capacity += maxAdditional(person, requested, index);
			}
			return Math.min(remaining, capacity);
		}


		private int maxAdditional(Person person, List<Task> tasks, int index) {
			List<Task> candidates = new ArrayList<>();
			for (int taskIndex = index; taskIndex < tasks.size(); taskIndex++) {
				Task task = tasks.get(taskIndex);
				if (fits(person, task, limits)) {
					candidates.add(task);
				}
			}
			candidates.sort(Comparator.comparing(Task::end));
			OffsetDateTime lastEnd = null;
			int total = 0;
			for (Task task : candidates) {
				if (lastEnd == null || !task.start().isBefore(lastEnd.plusHours(limits.restHours()))) {
					total++;
					lastEnd = task.end();
				}
			}
			return total;
		}
	}
}
