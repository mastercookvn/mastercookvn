package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsView;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class MealPreparationRecords {
	private final EntityManager entities;

	private final MealPricing pricing;

	private final BusinessClock clock;

	private final SurveyViews views;

	public MealPreparationRecords(EntityManager entities, MealPricing pricing, BusinessClock clock, SurveyViews views) {
		this.entities = entities;
		this.pricing = pricing;
		this.clock = clock;
		this.views = views;
	}


	Meal lock(UUID mealId) {
		var meal = entities.find(Meal.class, mealId);
		if (meal == null) {
			throw new BookingNotFoundException();
		}
		var order = entities.find(Order.class, meal.getOrder().getId(), LockModeType.PESSIMISTIC_WRITE);
		entities.refresh(order);
		entities.lock(meal, LockModeType.PESSIMISTIC_WRITE);
		entities.refresh(meal);
		if (order.getStatus() != DomainTypes.OrderStatus.PENDING
				|| meal.getStatus() != DomainTypes.MealStatus.PLANNED) {
			throw new BookingConflictException("Chỉ được sửa khảo sát và tài nguyên trước khi nhận đơn.");
		}
		return meal;
	}


	SurveyView survey(Meal meal, SurveyInput request, BusinessSettingsView settings, Account actor) {
		var existing = entities.createQuery("select s from SiteSurvey s where s.meal = :meal", SiteSurvey.class)
				.setParameter("meal", meal).getResultList();
		var survey = existing.isEmpty() ? new SiteSurvey() : existing.getFirst();
		survey.setMeal(meal);
		survey.setDistanceKm(request.distanceKm());
		survey.setNotes(request.notes() == null ? null : request.notes().strip());
		survey.setAgreedSurcharge(request.agreedSurcharge());
		survey.setSurchargeReason(request.surchargeReason());
		survey.setRecordedBy(actor);
		survey.setRecordedAt(clock.now());
		if (existing.isEmpty()) {
			entities.persist(survey);
		} else {
			entities.createQuery("delete from SurveyAnswer a where a.survey = :survey").setParameter("survey", survey)
					.executeUpdate();
		}
		for (var input : request.answers()) {
			var answer = new SurveyAnswer();
			answer.setSurvey(survey);
			answer.setSortOrder(input.sortOrder());
			answer.setQuestion(input.question().strip());
			answer.setAnswer(input.answer().strip());
			entities.persist(answer);
		}
		reprice(meal, request, settings);
		entities.flush();
		return views.views(List.of(meal.getId())).get(meal.getId());
	}


	void resourcePlan(Meal meal, ResourcePlanInput request, Account actor) {
		for (var line : request.manualEquipment()) {
			var type = entities.find(EquipmentType.class, line.equipmentTypeId());
			if (type == null || !type.isActive() || type.getBasis() != DomainTypes.EquipmentBasis.MANUAL) {
				throw new InvalidBookingException("Chỉ được nhập tay loại dụng cụ đang dùng có cơ sở nhập tay.");
			}
		}
		meal.setEquipmentStartsAt(request.equipmentStartsAt());
		meal.setEquipmentEndsAt(request.equipmentEndsAt());
		meal.getPlannedStaffByPosition().clear();
		request.plannedStaffByPosition().forEach((position, quantity) -> meal.getPlannedStaffByPosition()
				.put(DomainTypes.StaffPosition.valueOf(position.name()), quantity));
		meal.getResourcePlan().getManualEquipment().clear();
		request.manualEquipment().forEach(
				line -> meal.getResourcePlan().getManualEquipment().put(line.equipmentTypeId(), line.quantity()));
		meal.setStatusUpdatedBy(actor);
		meal.setStatusUpdatedAt(clock.now());
	}


	private void reprice(Meal meal, SurveyInput request, BusinessSettingsView settings) {
		var price = entities.createQuery("select p from MealPrice p where p.meal = :meal", MealPrice.class)
				.setParameter("meal", meal).getSingleResult();
		var base = new MealPricing.PricingBase(price.getDishAmount(), price.getServiceAmount(),
				meal.getStartsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate());
		var calculated = pricing.quote(base, settings.values(), request.distanceKm(), request.agreedSurcharge());
		price.setDeliveryFee(calculated.deliveryFee());
		price.setSurcharge(calculated.surcharge());
		var reason = request.surchargeReason();
		price.setSurchargeReason(reason == null || reason.isBlank()
				? calculated.surchargeReason()
				: (calculated.surchargeReason() == null
						? reason.strip()
						: calculated.surchargeReason() + " " + reason.strip()));
		price.setTaxRate(calculated.taxRate());
		price.setTaxAmount(calculated.taxAmount());
		price.setRoundingDifference(calculated.roundingDifference());
		price.setTotal(calculated.total());
	}
}
