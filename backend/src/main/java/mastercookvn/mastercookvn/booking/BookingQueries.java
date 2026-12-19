package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import jakarta.persistence.EntityManager;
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

	private final EntityManager entities;

	private final BookingReadModels views;

	private final ResourceHoldExpiry expiry;

	public BookingQueries(BookingAccess access, EntityManager entities, BookingReadModels views,
			ResourceHoldExpiry expiry) {
		this.access = access;
		this.entities = entities;
		this.views = views;
		this.expiry = expiry;
	}


	public OrderView order(UUID id) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		var scope = access.customerScope();
		expiry.expire();
		var order = Optional.ofNullable(entities.find(Order.class, id))
				.filter(row -> scope == null || scope.equals(row.getCustomer().getId()))
				.orElseThrow(BookingNotFoundException::new);
		entities.refresh(order);
		return views.order(order, entities
				.createQuery("select m from Meal m where m.order.id = :id order by m.startsAt, m.id", Meal.class)
				.setParameter("id", id).getResultList());
	}


	public PageResponse<OrderSummary> orders(OrderFilter filter, PageQuery page) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		expiry.expire();
		return views.orders(new BookingQueryPages.OrderScope(filter, access.customerScope()), page);
	}


	public MealView meal(UUID id) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT, Role.STOREKEEPER, Role.HR_MANAGER);
		expiry.expire();
		var meal = Optional.ofNullable(entities.find(Meal.class, id)).orElseThrow(BookingNotFoundException::new);
		boolean financial = access.financial();
		boolean operational = views.operationalReader();
		if (!financial && !operational && !meal.getOrder().getCustomer().getId().equals(access.customer().getId())) {
			throw new BookingNotFoundException();
		}
		return views.meals(List.of(meal), financial || !operational).getFirst();
	}


	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		access.require(Role.CONSULTANT, Role.STOREKEEPER, Role.HR_MANAGER, Role.ACCOUNTANT);
		expiry.expire();
		return views.mealPage(new BookingQueryPages.MealFilter(from, to, status), page);
	}
}
