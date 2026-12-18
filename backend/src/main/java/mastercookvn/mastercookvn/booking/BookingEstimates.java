package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Lazy
@Profile("!api-review")
public class BookingEstimates {
	private final MealPricing pricing;

	private final SettingsService settings;

	public BookingEstimates(MealPricing pricing, SettingsService settings) {
		this.pricing = pricing;
		this.settings = settings;
	}


	public EstimateView estimate(EstimateInput request) {
		if (request == null || request.meals() == null || request.meals().isEmpty()) {
			throw new InvalidBookingException("Cần ít nhất một bữa tiệc để tạm tính.");
		}
		var snapshot = settings.currentSnapshot();
		var meals = new ArrayList<MealEstimate>();
		var warnings = new ArrayList<BookingWarning>();
		for (int index = 0; index < request.meals().size(); index++) {
			var selection = pricing.select(request.meals().get(index), snapshot);
			var price = pricing.quote(selection, snapshot.values(), null, BigDecimal.ZERO);
			meals.add(new MealEstimate(index, price, true));
			if (selection.meal().menuSetId() == null
					&& selection.dishes().size() < snapshot.values().recommendedDishCount()) {
				warnings.add(new BookingWarning("FEWER_THAN_RECOMMENDED_DISHES", index, null,
						"Số món ít hơn khuyến nghị; bạn vẫn có thể tiếp tục đặt tiệc."));
			}
		}
		return EstimateView.builder().meals(List.copyOf(meals))
				.total(meals.stream().map(item -> item.price().total()).reduce(BigDecimal.ZERO, BigDecimal::add))
				.warnings(List.copyOf(warnings)).binding(false).build();
	}
}
