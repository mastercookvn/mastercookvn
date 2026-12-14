package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.AccountIdentityPolicy;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.accounts.CustomerRepository;
import mastercookvn.mastercookvn.accounts.Requester;
import mastercookvn.mastercookvn.accounts.RequesterLookup;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.booking.BookingDtos.CustomerOrderInput;
import mastercookvn.mastercookvn.booking.BookingDtos.EstimateInput;
import mastercookvn.mastercookvn.booking.BookingDtos.EstimateView;
import mastercookvn.mastercookvn.booking.BookingDtos.MealEstimate;
import mastercookvn.mastercookvn.booking.BookingDtos.MealInput;
import mastercookvn.mastercookvn.booking.BookingDtos.OnBehalfOrderInput;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderView;
import mastercookvn.mastercookvn.booking.MealDrafts.MealDraft;
import mastercookvn.mastercookvn.booking.MealDrafts.ServiceChoice;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.settings.BookingRules;
import mastercookvn.mastercookvn.settings.BookingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Price estimates and order submission (UC-DT-01, UC-DT-02). Prices always come from the server; a submitted order
 * is PENDING with PLANNED meals and reserves nothing.
 */
@Service
@Profile("!api-review")
public class OrderCreationService {
	private static final String CODE_FORMAT = "DH-%06d";

	private final OrderRepository orderRepository;

	private final MealRepository mealRepository;

	private final MealDishRepository dishRepository;

	private final MealServiceRepository serviceRepository;

	private final MealPriceRepository priceRepository;

	private final CustomerRepository customerRepository;

	private final MealDrafts drafts;

	private final BookingViews views;

	private final BookingSettings settings;

	private final RequesterLookup requesters;

	private final EntityManager entityManager;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public OrderCreationService(OrderRepository orderRepository, MealRepository mealRepository,
			MealDishRepository dishRepository, MealServiceRepository serviceRepository,
			MealPriceRepository priceRepository, CustomerRepository customerRepository, MealDrafts drafts,
			BookingViews views, BookingSettings settings, RequesterLookup requesters, EntityManager entityManager,
			BusinessClock clock) {
		this.orderRepository = orderRepository;
		this.mealRepository = mealRepository;
		this.dishRepository = dishRepository;
		this.serviceRepository = serviceRepository;
		this.priceRepository = priceRepository;
		this.customerRepository = customerRepository;
		this.drafts = drafts;
		this.views = views;
		this.settings = settings;
		this.requesters = requesters;
		this.entityManager = entityManager;
		this.clock = clock;
	}


	@Transactional(readOnly = true)
	public EstimateView estimate(EstimateInput request) {
		BookingRules rules = settings.current();
		List<MealDraft> meals = drafts.resolve(request.meals(), rules, false);
		List<MealEstimate> estimates = meals.stream()
				.map(draft -> new MealEstimate(draft.index(), draft.price(rules), true)).toList();
		BigDecimal total = estimates.stream().map(estimate -> estimate.price().total()).reduce(BigDecimal.ZERO,
				BigDecimal::add);
		return new EstimateView(estimates, total, MealDrafts.warnings(meals, rules), false);
	}


	@Transactional
	public OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request) {
		Requester requester = requesters.current();
		OrderView replayed = replay(idempotencyKey, requester);
		if (replayed != null) {
			return replayed;
		}
		if (requester.customerId() == null) {
			throw new CustomerProfileRequiredException();
		}
		Customer customer = entityManager.getReference(Customer.class, requester.customerId());
		return save(new NewOrder(customer, OrderChannel.ONLINE, request.notes(), request.meals()), idempotencyKey,
				requester);
	}


	@Transactional
	public OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request) {
		Requester requester = requesters.current();
		OrderView replayed = replay(idempotencyKey, requester);
		if (replayed != null) {
			return replayed;
		}
		Customer customer = findOrCreateCustomer(request);
		return save(new NewOrder(customer, OrderChannel.ON_BEHALF, request.notes(), request.meals()), idempotencyKey,
				requester);
	}


	private OrderView replay(UUID idempotencyKey, Requester requester) {
		return orderRepository.findByIdempotencyKey(idempotencyKey).map(order -> {
			if (!order.getCreatedBy().getId().equals(requester.accountId())) {
				throw new IdempotencyKeyReusedException();
			}
			return views.orderView(order, settings.current(), true);
		}).orElse(null);
	}


	/**
	 * Finds the profile by canonical phone or creates it without an account (UC-DT-02 1a). A different name on the
	 * same phone needs the consultant to confirm the existing profile (1e); an existing profile is never overwritten.
	 */
	private Customer findOrCreateCustomer(OnBehalfOrderInput request) {
		String phone = AccountIdentityPolicy.normalizePhone(request.customerPhone());
		String name = AccountIdentityPolicy.normalizeName(request.customerName());
		boolean created = customerRepository.insertIfAbsent(UUID.randomUUID(), name, phone) == 1;
		Customer customer = customerRepository.findForRegistration(phone).orElseThrow();
		if (created) {
			customer.setContactAddress(blankToNull(request.contactAddress()));
			return customer;
		}
		boolean sameName = AccountIdentityPolicy.normalizeName(customer.getName()).toLowerCase(Locale.ROOT)
				.equals(name.toLowerCase(Locale.ROOT));
		if (!sameName && !customer.getId().equals(request.confirmedCustomerId())) {
			throw new CustomerNameMismatchException(customer);
		}
		return customer;
	}


	private OrderView save(NewOrder request, UUID idempotencyKey, Requester requester) {
		BookingRules rules = settings.current();
		List<MealDraft> meals = drafts.resolve(request.meals(), rules, true);
		OffsetDateTime now = clock.now();
		Account creator = entityManager.getReference(Account.class, requester.accountId());

		Order order = new Order();
		order.setCode(CODE_FORMAT.formatted(orderRepository.nextCodeNumber()));
		order.setCustomer(request.customer());
		order.setCreatedBy(creator);
		order.setChannel(request.channel());
		order.setStatus(OrderStatus.PENDING);
		order.setCreatedAt(now);
		order.setNotes(blankToNull(request.notes()));
		order.setIdempotencyKey(idempotencyKey);
		Order saved = orderRepository.save(order);
		for (MealDraft draft : meals) {
			saveMeal(saved, draft, rules, creator, now);
		}
		return views.orderView(saved, rules, true);
	}


	private void saveMeal(Order order, MealDraft draft, BookingRules rules, Account creator, OffsetDateTime now) {
		MealInput input = draft.input();
		Meal meal = new Meal();
		meal.setOrder(order);
		meal.setEventType(input.eventType().strip());
		meal.setAddress(input.address().strip());
		meal.setStartsAt(input.startsAt());
		meal.setEndsAt(input.endsAt());
		meal.setOriginalServingTables(input.servingTables());
		meal.setServingTables(input.servingTables());
		meal.setSetupTables(input.setupTables());
		meal.setSetupChairs(input.setupChairs());
		meal.setContactName(blankToNull(input.contactName()));
		meal.setContactPhone(input.contactPhone() == null || input.contactPhone().isBlank()
				? null
				: AccountIdentityPolicy.normalizePhone(input.contactPhone()));
		meal.setNotes(blankToNull(input.notes()));
		meal.setMenuSet(draft.menuSet());
		meal.setStatus(MealStatus.PLANNED);
		meal.setStatusUpdatedBy(creator);
		meal.setStatusUpdatedAt(now);
		Meal savedMeal = mealRepository.save(meal);

		for (Dish dish : draft.dishes()) {
			MealDish line = new MealDish();
			line.setMeal(savedMeal);
			line.setDish(dish);
			line.setDishNameSnapshot(dish.getName());
			line.setStandardUnitPriceSnapshot(dish.getStandardPrice());
			dishRepository.save(line);
		}
		for (ServiceChoice choice : draft.services()) {
			MealService line = new MealService();
			line.setMeal(savedMeal);
			line.setService(choice.service());
			line.setNameSnapshot(choice.service().getName());
			line.setUnitSnapshot(choice.service().getUnit());
			line.setQuantity(choice.quantity());
			line.setUnitPriceSnapshot(choice.service().getUnitPrice());
			serviceRepository.save(line);
		}
		MealPrice price = new MealPrice();
		price.setMeal(savedMeal);
		MealPrices.apply(price, draft.price(rules));
		priceRepository.save(price);
	}


	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}


	private record NewOrder(Customer customer, OrderChannel channel, String notes, List<MealInput> meals) {
	}
}
