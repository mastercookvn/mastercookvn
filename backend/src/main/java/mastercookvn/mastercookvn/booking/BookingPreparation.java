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

	private final BookingAccess access;

	public BookingPreparation(MealPreparation meals, ResourceAvailability resources, ResourceHoldExpiry expiry,
			BookingAccess access) {
		this.meals = meals;
		this.resources = resources;
		this.expiry = expiry;
		this.access = access;
	}


	BookingDtos.SurveyView survey(UUID meal, BookingDtos.SurveyInput input) {
		access.require(mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT);
		expiry.expire();
		return meals.survey(meal, input);
	}


	void resourcePlan(UUID meal, BookingDtos.ResourcePlanInput input) {
		access.require(mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT);
		expiry.expire();
		meals.resourcePlan(meal, input);
	}


	BookingDtos.AvailabilityView availability(UUID order) {
		return resources.check(order);
	}
}
