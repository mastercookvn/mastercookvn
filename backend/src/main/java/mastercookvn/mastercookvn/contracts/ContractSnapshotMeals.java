package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractSnapshotMeals {
	private final EntityManager entities;

	private final BookingMealViews views;

	private final MealPricing pricing;

	public ContractSnapshotMeals(EntityManager entities, BookingMealViews views, MealPricing pricing) {
		this.entities = entities;
		this.views = views;
		this.pricing = pricing;
	}


	public List<ContractMealSnapshot> capture(List<Meal> meals, BusinessSettingsInput policy,
			IssueContractInput request) {
		var surcharges = surcharges(meals, request);
		var result = new ArrayList<ContractMealSnapshot>();
		for (var meal : views.views(meals, true)) {
			validateCatalog(meal.id());
			var survey = entities.createQuery("select s from SiteSurvey s where s.meal.id = :meal", SiteSurvey.class)
					.setParameter("meal", meal.id()).getResultStream().findFirst()
					.orElseThrow(() -> new BookingConflictException("Mọi bữa phải có khảo sát trước khi nhận đơn."));
			var agreed = surcharges.get(meal.id());
			if (agreed != null && (agreed.amount().compareTo(survey.getAgreedSurcharge()) != 0
					|| !java.util.Objects.equals(normalize(agreed.reason()), normalize(survey.getSurchargeReason())))) {
				throw new BookingConflictException("Phụ thu phải khớp thỏa thuận đã ghi trong khảo sát.");
			}
			var base = new MealPricing.PricingBase(meal.price().dishAmount(), meal.price().serviceAmount(),
					meal.startsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate());
			var price = pricing.quote(base, policy, survey.getDistanceKm(), survey.getAgreedSurcharge());
			String reason = String.join(" ",
					java.util.stream.Stream.of(price.surchargeReason(), survey.getSurchargeReason())
							.filter(value -> value != null && !value.isBlank()).toList());
			price = price.toBuilder().surchargeReason(reason.isEmpty() ? null : reason).build();
			result.add(new ContractMealSnapshot(meal.id(), meal.eventType(), meal.address(), meal.startsAt(),
					meal.endsAt(), meal.servingTables(), meal.setupTables(), meal.setupChairs(), meal.dishes(),
					meal.services(), price, compensation(meal.manualEquipment(), policy)));
		}
		return List.copyOf(result);
	}


	private java.util.Map<UUID, AgreedSurcharge> surcharges(List<Meal> meals, IssueContractInput request) {
		var result = new HashMap<UUID, AgreedSurcharge>();
		for (var surcharge : request.surcharges()) {
			if (meals.stream().noneMatch(meal -> meal.getId().equals(surcharge.mealId()))
					|| result.put(surcharge.mealId(), surcharge) != null) {
				throw new BookingConflictException("Phụ thu phải thuộc đúng bữa của đơn và không trùng.");
			}
		}
		return result;
	}


	private List<CompensationSnapshot> compensation(List<BookingDtos.EquipmentDemandInput> manual,
			BusinessSettingsInput policy) {
		return entities.createQuery("select t from EquipmentType t order by t.id", EquipmentType.class)
				.getResultStream()
				.filter(type -> type.isActive() || manual.stream()
						.anyMatch(item -> item.equipmentTypeId().equals(type.getId()) && item.quantity() > 0))
				.map(type -> new CompensationSnapshot(type.getId(), type.getName(), type.getCompensation())).toList();
	}


	private void validateCatalog(UUID meal) {
		Long invalidDishes = entities.createQuery("""
				select count(d) from MealDish d where d.meal.id = :meal
				and (d.dish.available = false or d.dish.category.active = false)
				""", Long.class).setParameter("meal", meal).getSingleResult();
		Long invalidServices = entities.createQuery("""
				select count(s) from MealService s where s.meal.id = :meal and s.service.active = false
				""", Long.class).setParameter("meal", meal).getSingleResult();
		Long dishes = entities.createQuery("select count(d) from MealDish d where d.meal.id = :meal", Long.class)
				.setParameter("meal", meal).getSingleResult();
		if (dishes == 0 || invalidDishes > 0 || invalidServices > 0) {
			throw new BookingConflictException("Món hoặc dịch vụ không còn phục vụ.");
		}
	}


	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
