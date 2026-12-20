package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumPricing {
	private final ContractContent content;

	private final BusinessClock clock;

	private final EntityManager entities;

	private final MealPricing pricing;

	public AddendumPricing(ContractContent content, BusinessClock clock, EntityManager entities, MealPricing pricing) {
		this.content = content;
		this.clock = clock;
		this.entities = entities;
		this.pricing = pricing;
	}


	public void requireDeadlines(Contract contract, Meal meal, ContractDtos.AddendumInput input) {
		var policy = content.payload(contract.getContentSnapshot()).settings().values();
		if (!input.dishReplacements().isEmpty()
				&& meal.getStartsAt().isBefore(clock.now().plusDays(policy.dishChangeDeadlineDays()))) {
			throw new BookingConflictException("Đổi món phải trước giờ bắt đầu ít nhất số ngày quy định.");
		}
		if (input.servingTables() != null
				&& meal.getStartsAt().isBefore(clock.now().plusDays(policy.tableChangeDeadlineDays()))) {
			throw new BookingConflictException("Đổi bàn phải trước giờ bắt đầu ít nhất số ngày quy định.");
		}
		requireReduction(contract, meal, input.servingTables());
	}


	private void requireReduction(Contract contract, Meal meal, Integer tables) {
		var policy = content.payload(contract.getContentSnapshot()).settings().values();
		int original = content.decode(contract.getContentSnapshot()).issuedMeals().stream()
				.filter(item -> item.mealId().equals(meal.getId())).findFirst().orElseThrow().servingTables();
		int reduction = policy.maximumTableReductionRate().multiply(BigDecimal.valueOf(original))
				.setScale(0, RoundingMode.DOWN).intValueExact();
		if (tables != null && tables < original - reduction) {
			throw new BookingConflictException("Tổng giảm bàn vượt giới hạn trên số bàn ký ban đầu.");
		}
	}


	public String applicationIssue(Contract contract, Meal meal, ContractDtos.AddendumView value) {
		var policy = content.payload(contract.getContentSnapshot()).settings().values();
		if (value.before().servingTables() != value.after().servingTables()
				&& meal.getStartsAt().isBefore(clock.now().plusDays(policy.tableChangeDeadlineDays()))) {
			return "Đã quá hạn thay đổi số bàn.";
		}
		if (!value.before().dishes().equals(value.after().dishes())
				&& meal.getStartsAt().isBefore(clock.now().plusDays(policy.dishChangeDeadlineDays()))) {
			return "Đã quá hạn thay đổi món.";
		}
		return null;
	}


	public BookingDtos.PriceBreakdown quote(Contract contract, Meal meal, int tables,
			List<BookingDtos.MealDishView> dishes) {
		var survey = entities.createQuery("select s from SiteSurvey s where s.meal.id = :meal", SiteSurvey.class)
				.setParameter("meal", meal.getId()).getSingleResult();
		var stored = entities.createQuery("select p from MealPrice p where p.meal.id = :meal", MealPrice.class)
				.setParameter("meal", meal.getId()).getSingleResult();
		var food = dishes.stream().map(BookingDtos.MealDishView::standardUnitPriceSnapshot)
				.reduce(BigDecimal.ZERO, BigDecimal::add).multiply(BigDecimal.valueOf(tables));
		var base = new MealPricing.PricingBase(food, stored.getServiceAmount(),
				meal.getStartsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate());
		var result = pricing.quote(base, content.payload(contract.getContentSnapshot()).settings().values(),
				survey.getDistanceKm(), survey.getAgreedSurcharge());
		String reason = java.util.stream.Stream.of(result.surchargeReason(), survey.getSurchargeReason())
				.filter(value -> value != null && !value.isBlank()).collect(java.util.stream.Collectors.joining(" "));
		return result.toBuilder().surchargeReason(reason.isEmpty() ? null : reason).build();
	}
}
