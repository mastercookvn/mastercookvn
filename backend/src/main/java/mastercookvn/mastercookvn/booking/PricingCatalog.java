package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import mastercookvn.mastercookvn.catalog.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Lazy
@Profile("!api-review")
public class PricingCatalog {
	private final DishRepository dishes;

	private final MenuSetRepository menus;

	private final MenuSetDishRepository memberships;

	private final ServiceRepository services;

	public PricingCatalog(DishRepository dishes, MenuSetRepository menus, MenuSetDishRepository memberships,
			ServiceRepository services) {
		this.dishes = dishes;
		this.menus = menus;
		this.memberships = memberships;
		this.services = services;
	}


	public List<Dish> dishes(MealInput request) {
		boolean hasDishes = request.dishIds() != null && !request.dishIds().isEmpty();
		if ((request.menuSetId() != null) == hasDishes) {
			throw new InvalidBookingException("Chọn một set hoặc ít nhất một món tự chọn, không chọn đồng thời.");
		}
		var selected = request.menuSetId() == null ? selectedDishes(request) : menuDishes(request);
		if (selected.isEmpty()
				|| selected.stream().anyMatch(dish -> !dish.isAvailable() || !dish.getCategory().isActive())) {
			throw new InvalidBookingException("Thực đơn trống hoặc có món đã ngưng phục vụ.");
		}
		return selected;
	}


	public BigDecimal serviceAmount(List<ServiceSelection> selections) {
		var ids = new HashSet<java.util.UUID>();
		BigDecimal total = BigDecimal.ZERO;
		for (var selection : selections) {
			if (!ids.add(selection.serviceId())) {
				throw new InvalidBookingException("Dịch vụ không được chọn trùng.");
			}
			var service = services.findById(selection.serviceId())
					.orElseThrow(() -> new InvalidBookingException("Không tìm thấy dịch vụ đã chọn."));
			if (!service.isActive()) {
				throw new InvalidBookingException("Dịch vụ đã ngưng cung cấp.");
			}
			total = total.add(service.getUnitPrice().multiply(selection.quantity()));
		}
		return total;
	}


	private List<Dish> selectedDishes(MealInput request) {
		if (new HashSet<>(request.dishIds()).size() != request.dishIds().size()) {
			throw new InvalidBookingException("Món ăn không được chọn trùng.");
		}
		return request.dishIds().stream().map(id -> dishes.findById(id)
				.orElseThrow(() -> new InvalidBookingException("Không tìm thấy món ăn đã chọn."))).toList();
	}


	private List<Dish> menuDishes(MealInput request) {
		var menu = menus.findById(request.menuSetId())
				.orElseThrow(() -> new InvalidBookingException("Không tìm thấy set đã chọn."));
		if (!menu.isAvailable()) {
			throw new InvalidBookingException("Set đã ngưng phục vụ.");
		}
		return memberships.findWithDishByMenuSetIdIn(List.of(menu.getId())).stream().map(MenuSetDish::getDish).toList();
	}
}
