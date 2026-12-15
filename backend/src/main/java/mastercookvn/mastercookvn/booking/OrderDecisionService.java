package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.booking.BookingDtos.AvailabilityView;
import mastercookvn.mastercookvn.booking.BookingDtos.MealView;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderView;
import mastercookvn.mastercookvn.booking.BookingDtos.RejectOrder;
import mastercookvn.mastercookvn.booking.BookingViews.MealParts;
import mastercookvn.mastercookvn.booking.ResourceAvailability.Assessment;
import mastercookvn.mastercookvn.contracts.ContractDtos.CompensationSnapshot;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractMealSnapshot;
import mastercookvn.mastercookvn.contracts.ContractIssuance;
import mastercookvn.mastercookvn.equipment.EquipmentReservation;
import mastercookvn.mastercookvn.equipment.EquipmentReservationRepository;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.settings.BookingRules;
import mastercookvn.mastercookvn.settings.BookingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Availability check, acceptance and rejection of a whole order (UC-DT-04, UC-DT-05). Acceptance rechecks resources
 * and reserves every meal, then issues the contract, all in one transaction; there is no partial acceptance.
 */
@Service
@Profile("!api-review")
public class OrderDecisionService {
	/** Key of the transaction-scoped advisory lock taken by every capacity reservation. */
	static final long CAPACITY_LOCK_KEY = 0x6d63766e_00000001L;

	private final OrderRepository orderRepository;

	private final MealRepository mealRepository;

	private final EquipmentReservationRepository reservationRepository;

	private final ResourceAvailability availability;

	private final ContractIssuance contractIssuance;

	private final BookingViews views;

	private final BookingSettings settings;

	private final CurrentAccount currentAccount;

	private final EntityManager entityManager;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public OrderDecisionService(OrderRepository orderRepository, MealRepository mealRepository,
			EquipmentReservationRepository reservationRepository, ResourceAvailability availability,
			ContractIssuance contractIssuance, BookingViews views, BookingSettings settings,
			CurrentAccount currentAccount, EntityManager entityManager, BusinessClock clock) {
		this.orderRepository = orderRepository;
		this.mealRepository = mealRepository;
		this.reservationRepository = reservationRepository;
		this.availability = availability;
		this.contractIssuance = contractIssuance;
		this.views = views;
		this.settings = settings;
		this.currentAccount = currentAccount;
		this.entityManager = entityManager;
		this.clock = clock;
	}


	/** Expired temporary holds are ignored; the result does not guarantee the resources at acceptance. */
	@Transactional(readOnly = true)
	public AvailabilityView availability(UUID orderId) {
		Order order = orderRepository.findById(orderId).orElseThrow(OrderNotFoundException::new);
		return availability.assess(order, activeMeals(order), clock.now(), settings.current()).view();
	}


	@Transactional
	public OrderView accept(UUID orderId, UUID idempotencyKey) {
		Order replayed = orderRepository.findByAcceptanceIdempotencyKey(idempotencyKey).orElse(null);
		if (replayed != null) {
			if (!replayed.getId().equals(orderId)) {
				throw new IdempotencyKeyReusedException();
			}
			return views.orderView(replayed, settings.current(), true);
		}
		orderRepository.lockCapacity(CAPACITY_LOCK_KEY);
		Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow(OrderNotFoundException::new);
		if (order.getStatus() != OrderStatus.PENDING) {
			throw new OrderNotPendingException();
		}
		BookingRules rules = settings.current();
		OffsetDateTime now = clock.now();
		List<Meal> meals = activeMeals(order);
		MealParts parts = views.parts(meals);
		requireSurveys(meals, parts);
		Assessment assessment = availability.assess(order, meals, now, rules);
		if (!assessment.shortages().isEmpty()) {
			throw new InsufficientResourcesException(assessment.shortages());
		}

		OffsetDateTime holdExpiresAt = now.plusHours(rules.temporaryHoldHours());
		List<ContractMealSnapshot> snapshots = new ArrayList<>();
		for (Meal meal : meals) {
			Map<UUID, Integer> required = assessment.required().get(meal.getId());
			List<CompensationSnapshot> compensation = new ArrayList<>();
			required.forEach((typeId, quantity) -> {
				EquipmentType type = assessment.types().get(typeId);
				reserve(meal, type, quantity, holdExpiresAt);
				compensation.add(new CompensationSnapshot(typeId, type.getName(), type.getCompensation()));
			});
			snapshots.add(snapshot(views.mealView(meal, parts, true), compensation));
		}
		order.setStatus(OrderStatus.ACCEPTED);
		order.setTemporaryHoldExpiresAt(holdExpiresAt);
		order.setAcceptanceIdempotencyKey(idempotencyKey);
		contractIssuance.issue(order, snapshots, now, holdExpiresAt, rules);
		return views.orderView(order, rules, true);
	}


	@Transactional
	public OrderView reject(UUID orderId, RejectOrder request) {
		Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow(OrderNotFoundException::new);
		BookingRules rules = settings.current();
		String reason = request.reason().strip();
		if (order.getStatus() == OrderStatus.REJECTED && reason.equals(order.getRejectionReason())) {
			return views.orderView(order, rules, true);
		}
		if (order.getStatus() != OrderStatus.PENDING) {
			throw new OrderNotPendingException();
		}
		OffsetDateTime now = clock.now();
		Account consultant = currentAccountReference();
		order.setStatus(OrderStatus.REJECTED);
		order.setRejectionReason(reason);
		for (Meal meal : mealRepository.findByOrderIds(List.of(order.getId()))) {
			meal.setStatus(MealStatus.CANCELLED);
			meal.setStatusUpdatedBy(consultant);
			meal.setStatusUpdatedAt(now);
		}
		return views.orderView(order, rules, true);
	}


	private static void requireSurveys(List<Meal> meals, MealParts parts) {
		for (int index = 0; index < meals.size(); index++) {
			if (!parts.surveys().containsKey(meals.get(index).getId())) {
				throw new MealSurveyMissingException(index);
			}
		}
	}


	private List<Meal> activeMeals(Order order) {
		return mealRepository.findByOrderIds(List.of(order.getId())).stream()
				.filter(meal -> meal.getStatus() != MealStatus.CANCELLED).toList();
	}


	private void reserve(Meal meal, EquipmentType type, int quantity, OffsetDateTime expiresAt) {
		EquipmentReservation reservation = new EquipmentReservation();
		reservation.setMeal(meal);
		reservation.setEquipmentType(type);
		reservation.setQuantity(quantity);
		reservation.setStartsAt(meal.getEquipmentStartsAt());
		reservation.setEndsAt(meal.getEquipmentEndsAt());
		reservation.setStatus(EquipmentReservationStatus.TEMPORARY);
		reservation.setTemporaryExpiresAt(expiresAt);
		reservation.setIssued(false);
		reservationRepository.save(reservation);
	}


	private static ContractMealSnapshot snapshot(MealView meal, List<CompensationSnapshot> compensation) {
		return new ContractMealSnapshot(meal.id(), meal.eventType(), meal.address(), meal.startsAt(), meal.endsAt(),
				meal.servingTables(), meal.setupTables(), meal.setupChairs(), meal.dishes(), meal.services(),
				meal.price(), compensation);
	}


	private Account currentAccountReference() {
		return entityManager.getReference(Account.class, currentAccount.requireAccountId());
	}
}
