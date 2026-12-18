package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingQueries {
	private final BookingAccess access;

	private final OrderRepository orders;

	private final MealRepository meals;

	private final BookingReadModels views;

	public BookingQueries(BookingAccess access, OrderRepository orders, MealRepository meals, BookingReadModels views) {
		this.access = access;
		this.orders = orders;
		this.meals = meals;
		this.views = views;
	}


	public OrderView order(UUID id) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		var scope = access.customerScope();
		var order = orders.findById(id).filter(row -> scope == null || scope.equals(row.getCustomer().getId()))
				.orElseThrow(BookingNotFoundException::new);
		return views.order(order, meals.findByOrderId(id));
	}


	public PageResponse<OrderSummary> orders(OrderFilter filter, PageQuery page) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		return views.orders(new BookingQueryPages.OrderScope(filter, access.customerScope()), page);
	}


	public MealView meal(UUID id) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT, Role.STOREKEEPER, Role.HR_MANAGER);
		var meal = meals.findById(id).orElseThrow(BookingNotFoundException::new);
		boolean financial = access.financial();
		boolean operational = views.operationalReader();
		if (!financial && !operational && !meal.getOrder().getCustomer().getId().equals(access.customer().getId())) {
			throw new BookingNotFoundException();
		}
		return views.meals(List.of(meal), financial || !operational).getFirst();
	}


	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		access.require(Role.CONSULTANT, Role.STOREKEEPER, Role.HR_MANAGER, Role.ACCOUNTANT);
		return views.mealPage(new BookingQueryPages.MealFilter(from, to, status), page);
	}
}
