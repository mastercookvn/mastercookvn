package mastercookvn.mastercookvn.booking;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingMealViews {
	private final MealDishRepository dishes;

	private final MealServiceRepository services;

	private final MealPriceRepository prices;

	private final SurveyViews surveys;

	public BookingMealViews(MealDishRepository dishes, MealServiceRepository services, MealPriceRepository prices,
			SurveyViews surveys) {
		this.dishes = dishes;
		this.services = services;
		this.prices = prices;
		this.surveys = surveys;
	}


	public List<MealView> views(List<Meal> meals, boolean financial) {
		if (meals.isEmpty()) {
			return List.of();
		}
		if (!financial) {
			return meals.stream().map(meal -> base(meal).build()).toList();
		}
		var ids = meals.stream().map(Meal::getId).toList();
		var surveyViews = surveys.views(ids);
		var dishLines = dishes.findByMealIdIn(ids).stream()
				.collect(Collectors.groupingBy(line -> line.getMeal().getId()));
		var serviceLines = services.findByMealIdIn(ids).stream()
				.collect(Collectors.groupingBy(line -> line.getMeal().getId()));
		var mealPrices = prices.findByMealIdIn(ids).stream()
				.collect(Collectors.toMap(line -> line.getMeal().getId(), line -> line));
		return meals.stream().map(meal -> {
			var builder = base(meal);
			if (financial) {
				builder.contactName(meal.getContactName()).contactPhone(meal.getContactPhone()).notes(meal.getNotes())
						.dishes(dishLines.getOrDefault(meal.getId(), List.of()).stream()
								.map(line -> new MealDishView(line.getDish().getId(), line.getDishNameSnapshot(),
										line.getStandardUnitPriceSnapshot()))
								.toList())
						.services(serviceLines.getOrDefault(meal.getId(), List.of()).stream()
								.map(line -> new MealServiceView(line.getService().getId(), line.getNameSnapshot(),
										line.getUnitSnapshot(), line.getQuantity(), line.getUnitPriceSnapshot()))
								.toList())
						.price(price(mealPrices.get(meal.getId()))).survey(surveyViews.get(meal.getId()));
			}
			return builder.build();
		}).toList();
	}


	private MealView.MealViewBuilder base(Meal meal) {
		var positions = meal.getPlannedStaffByPosition().entrySet().stream().collect(
				Collectors.toMap(entry -> ApiTypes.StaffPosition.valueOf(entry.getKey().name()), Map.Entry::getValue));
		return MealView.builder().id(meal.getId()).orderId(meal.getOrder().getId()).eventType(meal.getEventType())
				.address(meal.getAddress()).startsAt(meal.getStartsAt()).endsAt(meal.getEndsAt())
				.equipmentStartsAt(meal.getEquipmentStartsAt()).equipmentEndsAt(meal.getEquipmentEndsAt())
				.originalServingTables(meal.getOriginalServingTables()).servingTables(meal.getServingTables())
				.setupTables(meal.getSetupTables()).setupChairs(meal.getSetupChairs()).plannedStaffByPosition(positions)
				.status(ApiTypes.MealStatus.valueOf(meal.getStatus().name()))
				.statusUpdatedById(meal.getStatusUpdatedBy() == null ? null : meal.getStatusUpdatedBy().getId())
				.statusUpdatedAt(meal.getStatusUpdatedAt()).dishes(List.of()).services(List.of())
				.manualEquipment(meal.getResourcePlan().getManualEquipment().entrySet().stream()
						.sorted(Map.Entry.comparingByKey())
						.map(entry -> new EquipmentDemandInput(entry.getKey(), entry.getValue())).toList());
	}


	private PriceBreakdown price(MealPrice price) {
		return price == null
				? null
				: PriceBreakdown.builder().dishAmount(price.getDishAmount()).serviceAmount(price.getServiceAmount())
						.deliveryFee(price.getDeliveryFee()).surcharge(price.getSurcharge())
						.surchargeReason(price.getSurchargeReason()).taxRate(price.getTaxRate())
						.taxAmount(price.getTaxAmount()).roundingDifference(price.getRoundingDifference())
						.total(price.getTotal()).build();
	}
}
