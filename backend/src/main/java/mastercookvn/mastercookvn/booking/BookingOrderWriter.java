package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingOrderWriter {
	private final EntityManager entities;

	private final MealPricing pricing;

	private final SettingsService settings;

	private final BusinessClock clock;

	public BookingOrderWriter(EntityManager entities, MealPricing pricing, SettingsService settings,
			BusinessClock clock) {
		this.entities = entities;
		this.pricing = pricing;
		this.settings = settings;
		this.clock = clock;
	}


	public List<PreparedMeal> prepare(List<MealInput> inputs) {
		if (inputs == null || inputs.isEmpty()) {
			throw new InvalidBookingException("Đơn phải có ít nhất một bữa tiệc.");
		}
		var snapshot = settings.currentSnapshot();
		return inputs.stream().map(input -> {
			var selection = pricing.select(input, snapshot);
			return new PreparedMeal(input, selection,
					pricing.quote(selection, snapshot.values(), null, BigDecimal.ZERO),
					input.menuSetId() == null && selection.dishes().size() < snapshot.values().recommendedDishCount());
		}).toList();
	}


	public Order save(Submission submission, List<PreparedMeal> meals) {
		var order = new Order();
		order.setCode("DT-" + UUID.randomUUID());
		order.setCreatedBy(submission.actor());
		order.setCustomer(submission.customer());
		order.setChannel(submission.channel());
		order.setStatus(DomainTypes.OrderStatus.PENDING);
		order.setCreatedAt(clock.now());
		order.setNotes(submission.notes());
		entities.persist(order);
		for (var prepared : meals) {
			saveMeal(order, prepared);
		}
		entities.flush();
		return order;
	}


	private void saveMeal(Order order, PreparedMeal prepared) {
		var input = prepared.input();
		var meal = new Meal();
		meal.setOrder(order);
		meal.setEventType(input.eventType().strip());
		meal.setAddress(input.address().strip());
		meal.setStartsAt(input.startsAt());
		meal.setEndsAt(input.endsAt());
		meal.setOriginalServingTables(input.servingTables());
		meal.setServingTables(input.servingTables());
		meal.setSetupTables(input.setupTables());
		meal.setSetupChairs(input.setupChairs());
		meal.setContactName(input.contactName());
		meal.setContactPhone(input.contactPhone());
		meal.setNotes(input.notes());
		meal.setStatus(DomainTypes.MealStatus.PLANNED);
		meal.setStatusUpdatedBy(order.getCreatedBy());
		meal.setStatusUpdatedAt(order.getCreatedAt());
		entities.persist(meal);
		if (prepared.shortMenuWarning()) {
			order.getShortMenuWarnings().add(meal.getId());
		}
		saveSelections(meal, prepared);
		savePrice(meal, prepared.price());
	}


	private void saveSelections(Meal meal, PreparedMeal prepared) {
		for (var dish : prepared.selection().dishes()) {
			var line = new MealDish();
			line.setMeal(meal);
			line.setDish(dish);
			line.setDishNameSnapshot(dish.getName());
			line.setStandardUnitPriceSnapshot(dish.getStandardPrice());
			entities.persist(line);
		}
		for (var selection : prepared.input().services()) {
			var service = entities.find(mastercookvn.mastercookvn.catalog.Service.class, selection.serviceId());
			var line = new MealService();
			line.setMeal(meal);
			line.setService(service);
			line.setNameSnapshot(service.getName());
			line.setUnitSnapshot(service.getUnit());
			line.setUnitPriceSnapshot(service.getUnitPrice());
			line.setQuantity(selection.quantity());
			entities.persist(line);
		}
	}


	private void savePrice(Meal meal, PriceBreakdown price) {
		var stored = new MealPrice();
		stored.setMeal(meal);
		stored.setDishAmount(price.dishAmount());
		stored.setServiceAmount(price.serviceAmount());
		stored.setDeliveryFee(price.deliveryFee());
		stored.setSurcharge(price.surcharge());
		stored.setSurchargeReason(price.surchargeReason());
		stored.setTaxRate(price.taxRate());
		stored.setTaxAmount(price.taxAmount());
		stored.setRoundingDifference(price.roundingDifference());
		stored.setTotal(price.total());
		entities.persist(stored);
	}

	public record PreparedMeal(MealInput input, MealPricing.Selection selection, PriceBreakdown price,
			boolean shortMenuWarning) {
	}

	public record Submission(Account actor, Customer customer, DomainTypes.OrderChannel channel, String notes) {
	}
}
