package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.equipment.EquipmentCountDetails.CountAssessment;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentStock {
	private final EquipmentTypeRepository types;

	private final EquipmentReservationRepository reservations;

	private final EquipmentActors actors;

	public EquipmentStock(EquipmentTypeRepository types, EquipmentReservationRepository reservations,
			EquipmentActors actors) {
		this.types = types;
		this.reservations = reservations;
		this.actors = actors;
	}


	Map<UUID, EquipmentType> lockTypes(Collection<UUID> typeIds) {
		Map<UUID, EquipmentType> locked = types.findAllByIdForUpdate(typeIds).stream()
				.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		if (locked.size() != typeIds.size()) {
			throw new EquipmentTypeNotFoundException();
		}
		return locked;
	}


	Map<UUID, EquipmentType> findTypes(Collection<UUID> typeIds) {
		Map<UUID, EquipmentType> found = types.findByIdIn(typeIds).stream()
				.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		if (found.size() != typeIds.size()) {
			throw new EquipmentTypeNotFoundException();
		}
		return found;
	}


	Map<UUID, Integer> plannedQuantities(UUID mealId) {
		List<EquipmentReservation> planned = reservations.findByMealIdAndStatusNot(mealId,
				EquipmentReservationStatus.RELEASED);
		return planned.stream().collect(Collectors.groupingBy(reservation -> reservation.getEquipmentType().getId(),
				Collectors.summingInt(EquipmentReservation::getQuantity)));
	}


	Map<UUID, Integer> requirePlannedQuantities(UUID mealId) {
		var planned = plannedQuantities(mealId);
		if (planned.isEmpty()) {
			throw new MealEquipmentNotReservedException();
		}
		return planned;
	}


	void markIssued(UUID mealId, boolean issued) {
		reservations.findByMealIdAndStatusNot(mealId, EquipmentReservationStatus.RELEASED)
				.forEach(reservation -> reservation.setIssued(issued));
	}


	OffsetDateTime issue(Meal meal, List<EquipmentIssueLine> lines) {
		Map<UUID, EquipmentType> locked = lockTypes(
				lines.stream().map(line -> line.getEquipmentType().getId()).collect(Collectors.toSet()));
		OffsetDateTime now = actors.now();
		requireAvailable(meal, lines, locked, now);
		for (EquipmentIssueLine line : lines) {
			EquipmentType type = locked.get(line.getEquipmentType().getId());
			type.setReady(type.getReady() - line.getQuantity());
			type.setInUse(type.getInUse() + line.getQuantity());
		}
		markIssued(meal.getId(), true);
		return now;
	}


	void receive(CountAssessment assessment) {
		Map<UUID, EquipmentType> locked = lockTypes(
				assessment.lines().stream().map(line -> line.getEquipmentType().getId()).collect(Collectors.toSet()));
		for (EquipmentIssueLine line : assessment.lines()) {
			CountLineInput input = assessment.inputs().get(line.getId());
			EquipmentType type = locked.get(line.getEquipmentType().getId());
			type.setReady(type.getReady() + input.returnedGood());
			type.setDamaged(type.getDamaged() + input.damaged());
			type.setInUse(type.getInUse() - line.getQuantity());
			type.setOwned(type.getOwned() - input.lost());
		}
	}


	private void requireAvailable(Meal meal, List<EquipmentIssueLine> lines, Map<UUID, EquipmentType> locked,
			OffsetDateTime now) {
		ReservationWindow window = new ReservationWindow(
				meal.getEquipmentStartsAt() == null ? meal.getStartsAt() : meal.getEquipmentStartsAt(),
				meal.getEquipmentEndsAt() == null ? meal.getEndsAt() : meal.getEquipmentEndsAt());
		List<String> shortages = new ArrayList<>();
		for (EquipmentIssueLine line : lines) {
			EquipmentType type = locked.get(line.getEquipmentType().getId());
			long reservedByOthers = reservations.quantityReservedByOtherMeals(type.getId(), meal.getId(), window, now);
			if (line.getQuantity() > type.getReady() - reservedByOthers) {
				shortages.add(type.getName());
			}
		}
		if (!shortages.isEmpty()) {
			throw new InsufficientEquipmentException(shortages);
		}
	}
}
