package mastercookvn.mastercookvn.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ResourceCapacityEvaluation {
	private final EquipmentCapacity equipment;

	private final StaffCapacity staff;

	private final SettingsService settings;

	private final BusinessClock clock;

	public ResourceCapacityEvaluation(EquipmentCapacity equipment, StaffCapacity staff, SettingsService settings,
			BusinessClock clock) {
		this.equipment = equipment;
		this.staff = staff;
		this.settings = settings;
		this.clock = clock;
	}


	BookingDtos.AvailabilityView evaluate(UUID order, List<Meal> meals) {
		return evaluate(order, meals, java.util.Map.of());
	}


	public BookingDtos.AvailabilityView evaluate(UUID order, List<Meal> meals, java.util.Map<UUID, Proposed> proposed) {
		if (meals.isEmpty()) {
			throw new InvalidBookingException("Đơn phải có ít nhất một bữa tiệc.");
		}
		var policy = settings.currentSnapshot().values();
		var now = clock.now();
		var equipmentViews = equipment.evaluate(new EquipmentCapacity.Evaluation(meals, proposed), policy, now);
		var staffViews = staff.evaluate(meals, policy, now);
		var warnings = new ArrayList<BookingDtos.BookingWarning>();
		var views = new ArrayList<BookingDtos.MealAvailability>();
		for (Meal meal : meals) {
			var items = equipmentViews.get(meal.getId());
			var people = staffViews.get(meal.getId());
			for (var item : items) {
				if (item.belowMinimum()) {
					warnings.add(new BookingDtos.BookingWarning("EQUIPMENT_BELOW_MINIMUM", null, meal.getId(),
							"Dụng cụ dưới tồn tối thiểu: " + item.name()));
				}
			}
			boolean sufficient = items.stream().allMatch(item -> item.shortage() == 0)
					&& people.stream().allMatch(item -> item.shortage() == 0);
			views.add(BookingDtos.MealAvailability.builder().mealId(meal.getId()).sufficient(sufficient)
					.staffStartsAt(meal.getStartsAt().minusHours(policy.staffArrivalBeforeHours()))
					.staffEndsAt(meal.getEndsAt()).equipment(items).staff(people).build());
		}
		return BookingDtos.AvailabilityView.builder().orderId(order).checkedAt(now)
				.sufficient(views.stream().allMatch(BookingDtos.MealAvailability::sufficient)).meals(List.copyOf(views))
				.warnings(List.copyOf(warnings)).build();
	}

	public record Proposed(int servingTables, int setupTables) {
	}
}
