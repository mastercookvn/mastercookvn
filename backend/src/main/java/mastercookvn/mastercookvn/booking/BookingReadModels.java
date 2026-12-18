package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import mastercookvn.mastercookvn.accounts.AccountDtos.CustomerView;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingReadModels {
	private final BookingMealViews mealViews;

	private final BookingQueryPages pages;

	public BookingReadModels(BookingMealViews mealViews, BookingQueryPages pages) {
		this.mealViews = mealViews;
		this.pages = pages;
	}


	public OrderView order(Order order, List<Meal> meals) {
		var views = mealViews.views(meals, true);
		var customer = order.getCustomer();
		var warnings = new ArrayList<BookingWarning>();
		for (int index = 0; index < views.size(); index++) {
			var meal = views.get(index);
			if (order.getShortMenuWarnings().contains(meal.id())) {
				warnings.add(new BookingWarning("FEWER_THAN_RECOMMENDED_DISHES", index, meal.id(),
						"Thực đơn có ít món hơn số lượng khuyến nghị."));
			}
		}
		var contract = pages.contract(order.getId());
		return OrderView.builder().id(order.getId()).code(order.getCode())
				.customer(new CustomerView(customer.getId(), customer.getName(), customer.getPhone(),
						customer.getContactAddress(), customer.getNotes()))
				.createdById(order.getCreatedBy().getId())
				.channel(ApiTypes.OrderChannel.valueOf(order.getChannel().name()))
				.status(ApiTypes.OrderStatus.valueOf(order.getStatus().name())).createdAt(order.getCreatedAt())
				.notes(order.getNotes()).rejectionReason(order.getRejectionReason()).contractId(contract.id())
				.temporaryHoldExpiresAt(contract.holdDeadline()).meals(views).warnings(warnings)
				.total(views.stream().filter(view -> view.price() != null).map(view -> view.price().total())
						.reduce(BigDecimal.ZERO, BigDecimal::add))
				.build();
	}


	public List<MealView> meals(List<Meal> meals, boolean financial) {
		return mealViews.views(meals, financial);
	}


	public PageResponse<OrderSummary> orders(BookingQueryPages.OrderScope filter, PageQuery page) {
		return pages.orders(filter, page);
	}


	public PageResponse<MealSummary> mealPage(BookingQueryPages.MealFilter filter, PageQuery page) {
		return pages.meals(filter, page);
	}


	public boolean operationalReader() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(),
				new Role[]{Role.HR_MANAGER, Role.STOREKEEPER});
	}
}
