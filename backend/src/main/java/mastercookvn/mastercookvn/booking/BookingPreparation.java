package mastercookvn.mastercookvn.booking;

import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class BookingPreparation {
	private final MealPreparation meals;

	private final ResourceAvailability resources;

	private final ResourceHoldExpiry expiry;

	private final BookingDecision decision;

	public BookingPreparation(MealPreparation meals, ResourceAvailability resources, ResourceHoldExpiry expiry,
			BookingDecision decision) {
		this.meals = meals;
		this.resources = resources;
		this.expiry = expiry;
		this.decision = decision;
	}


	BookingDtos.SurveyView survey(UUID meal, BookingDtos.SurveyInput input) {
		decision.requireConsultant();
		expiry.expire();
		return meals.survey(meal, input);
	}


	void resourcePlan(UUID meal, BookingDtos.ResourcePlanInput input) {
		decision.requireConsultant();
		expiry.expire();
		meals.resourcePlan(meal, input);
	}


	BookingDtos.AvailabilityView availability(UUID order) {
		return resources.check(order);
	}


	void accept(UUID order, UUID key, mastercookvn.mastercookvn.contracts.ContractDtos.IssueContractInput input) {
		decision.accept(order, key, input);
	}


	void reject(UUID order, BookingDtos.RejectOrder input) {
		decision.requireConsultant();
		expiry.expire();
		decision.reject(order, input);
	}
}
