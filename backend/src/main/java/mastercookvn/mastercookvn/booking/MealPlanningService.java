package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingDtos.EquipmentDemandInput;
import mastercookvn.mastercookvn.booking.BookingDtos.MealView;
import mastercookvn.mastercookvn.booking.BookingDtos.ResourcePlanInput;
import mastercookvn.mastercookvn.booking.BookingDtos.SurveyAnswerInput;
import mastercookvn.mastercookvn.booking.BookingDtos.SurveyInput;
import mastercookvn.mastercookvn.booking.BookingDtos.SurveyView;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.equipment.EquipmentTypeNotFoundException;
import mastercookvn.mastercookvn.equipment.EquipmentTypeRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BookingRules;
import mastercookvn.mastercookvn.settings.BookingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Work on a pending order's meals before acceptance: the site survey with its delivery fee, agreed surcharge and
 * holiday surcharge (UC-DT-03) and the resource plan (UC-DT-04). Both lock the order so they cannot race its
 * acceptance.
 */
@Service
@Profile("!api-review")
public class MealPlanningService {
	private final OrderRepository orderRepository;

	private final MealRepository mealRepository;

	private final MealPriceRepository priceRepository;

	private final SiteSurveyRepository surveyRepository;

	private final SurveyAnswerRepository answerRepository;

	private final MealEquipmentDemandRepository demandRepository;

	private final EquipmentTypeRepository typeRepository;

	private final BookingViews views;

	private final BookingSettings settings;

	private final CurrentAccount currentAccount;

	private final EntityManager entityManager;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public MealPlanningService(OrderRepository orderRepository, MealRepository mealRepository,
			MealPriceRepository priceRepository, SiteSurveyRepository surveyRepository,
			SurveyAnswerRepository answerRepository, MealEquipmentDemandRepository demandRepository,
			EquipmentTypeRepository typeRepository, BookingViews views, BookingSettings settings,
			CurrentAccount currentAccount, EntityManager entityManager, BusinessClock clock) {
		this.orderRepository = orderRepository;
		this.mealRepository = mealRepository;
		this.priceRepository = priceRepository;
		this.surveyRepository = surveyRepository;
		this.answerRepository = answerRepository;
		this.demandRepository = demandRepository;
		this.typeRepository = typeRepository;
		this.views = views;
		this.settings = settings;
		this.currentAccount = currentAccount;
		this.entityManager = entityManager;
		this.clock = clock;
	}


	/**
	 * Saves or replaces the meal's survey. The delivery fee is max(0, distance − TS15) × TS16; the reference radius
	 * (TS17) is only displayed and never checked. The holiday surcharge is entered by the consultant (omitted means
	 * 0) because there is no holiday list. Edits record the editor and time.
	 */
	@Transactional
	public SurveyView survey(UUID mealId, SurveyInput request) {
		Meal meal = editableMeal(mealId);
		BookingRules rules = settings.current();
		SiteSurvey survey = surveyRepository.findByMealId(meal.getId()).orElseGet(SiteSurvey::new);
		survey.setMeal(meal);
		survey.setDistanceKm(request.distanceKm());
		survey.setNotes(blankToNull(request.notes()));
		survey.setRecordedBy(entityManager.getReference(Account.class, currentAccount.requireAccountId()));
		survey.setRecordedAt(clock.now());
		SiteSurvey saved = surveyRepository.save(survey);
		List<SurveyAnswer> answers = replaceAnswers(saved, request.answers());

		MealPrice price = priceRepository.findByMealId(meal.getId()).orElseThrow();
		BigDecimal deliveryFee = BookingPricing.deliveryFee(request.distanceKm(), rules.freeDeliveryRadiusKm(),
				rules.deliveryFeePerKm());
		BigDecimal holidaySurcharge = request.holidaySurcharge() == null ? BigDecimal.ZERO : request.holidaySurcharge();
		MealPrices.apply(price,
				BookingPricing.price(new MealCharges(price.getDishAmount(), price.getServiceAmount(), deliveryFee,
						request.agreedSurcharge(), blankToNull(request.surchargeReason()), holidaySurcharge),
						price.getTaxRate(), rules.moneyRoundingUnit()));
		return BookingViews.surveyView(saved, answers, price);
	}


	/**
	 * Saves the equipment window, planned headcount per position and hand-entered quantities of bulky items. The
	 * equipment window must cover the service and the cleaning period after return (TS19). The staff window is
	 * derived from the meal times and is not stored.
	 */
	@Transactional
	public MealView resourcePlan(UUID mealId, ResourcePlanInput request) {
		Meal meal = editableMeal(mealId);
		BookingRules rules = settings.current();
		OffsetDateTime cleanedBy = meal.getEndsAt().plusHours(rules.equipmentCleaningBufferHours());
		if (request.equipmentStartsAt().isAfter(meal.getStartsAt()) || request.equipmentEndsAt().isBefore(cleanedBy)) {
			throw new ResourceWindowInvalidException();
		}
		meal.setEquipmentStartsAt(request.equipmentStartsAt());
		meal.setEquipmentEndsAt(request.equipmentEndsAt());
		meal.getPlannedStaffByPosition().clear();
		request.plannedStaffByPosition().forEach(
				(position, quantity) -> meal.getPlannedStaffByPosition().put(StaffPosition.valueOf(position.name()), quantity));
		replaceManualEquipment(meal, request.manualEquipment());
		return views.mealView(meal, views.parts(List.of(meal)), true);
	}


	private Meal editableMeal(UUID mealId) {
		Meal meal = mealRepository.findById(mealId).orElseThrow(MealNotFoundException::new);
		Order order = orderRepository.findByIdForUpdate(meal.getOrder().getId()).orElseThrow(OrderNotFoundException::new);
		entityManager.refresh(meal);
		if (order.getStatus() != OrderStatus.PENDING || meal.getStatus() != MealStatus.PLANNED) {
			throw new OrderNotPendingException();
		}
		return meal;
	}


	private List<SurveyAnswer> replaceAnswers(SiteSurvey survey, List<SurveyAnswerInput> inputs) {
		List<SurveyAnswer> existing = new ArrayList<>(answerRepository.findBySurveyIds(List.of(survey.getId())));
		List<SurveyAnswer> answers = new ArrayList<>();
		for (SurveyAnswerInput input : inputs) {
			SurveyAnswer answer = existing.isEmpty() ? new SurveyAnswer() : existing.removeFirst();
			answer.setSurvey(survey);
			answer.setSortOrder(input.sortOrder());
			answer.setQuestion(input.question().strip());
			answer.setAnswer(input.answer().strip());
			answers.add(answerRepository.save(answer));
		}
		existing.forEach(entityManager::remove);
		answers.sort((left, right) -> Integer.compare(left.getSortOrder(), right.getSortOrder()));
		return answers;
	}


	private void replaceManualEquipment(Meal meal, List<EquipmentDemandInput> inputs) {
		Set<UUID> typeIds = new HashSet<>();
		for (EquipmentDemandInput input : inputs) {
			if (!typeIds.add(input.equipmentTypeId())) {
				throw new DuplicateMealItemException(mealIndex(meal));
			}
		}
		Map<UUID, EquipmentType> types = typeIds.isEmpty()
				? Map.of()
				: typeRepository.findByIdIn(typeIds).stream()
						.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		Map<UUID, MealEquipmentDemand> existing = new HashMap<>();
		demandRepository.findByMealIds(List.of(meal.getId()))
				.forEach(demand -> existing.put(demand.getEquipmentType().getId(), demand));
		for (EquipmentDemandInput input : inputs) {
			EquipmentType type = manualType(types.get(input.equipmentTypeId()));
			MealEquipmentDemand demand = existing.remove(type.getId());
			if (demand == null) {
				demand = new MealEquipmentDemand();
				demand.setId(new MealEquipmentDemand.Key(meal.getId(), type.getId()));
				demand.setMeal(meal);
				demand.setEquipmentType(type);
			}
			demand.setQuantity(input.quantity());
			demandRepository.save(demand);
		}
		existing.values().forEach(entityManager::remove);
	}


	private static EquipmentType manualType(EquipmentType type) {
		if (type == null) {
			throw new EquipmentTypeNotFoundException();
		}
		if (type.getBasis() != EquipmentBasis.MANUAL) {
			throw new ManualEquipmentNotAllowedException();
		}
		return type;
	}


	private int mealIndex(Meal meal) {
		List<Meal> meals = mealRepository.findByOrderIds(List.of(meal.getOrder().getId()));
		return meals.indexOf(meal);
	}


	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
