package mastercookvn.mastercookvn.contracts;

import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractDrafts {
	private final EntityManager entities;

	private final ContractSnapshotMeals snapshots;

	private final SettingsService settings;

	private final Validator validator;

	public ContractDrafts(EntityManager entities, ContractSnapshotMeals snapshots, SettingsService settings,
			Validator validator) {
		this.entities = entities;
		this.snapshots = snapshots;
		this.settings = settings;
		this.validator = validator;
	}


	public void validate(ContractDtos.IssueContractInput request) {
		if (request == null || !validator.validate(request).isEmpty()) {
			throw new InvalidBookingException("Điều khoản hoặc phụ thu không hợp lệ.");
		}
	}


	public Order order(UUID id) {
		var order = entities.find(Order.class, id);
		if (order == null) {
			throw new BookingNotFoundException();
		}
		return order;
	}


	public List<Meal> meals(UUID order) {
		return entities.createQuery("select m from Meal m where m.order.id = :order order by m.id", Meal.class)
				.setParameter("order", order).getResultList();
	}


	public ContractContent.Payload capture(Order order, List<Meal> meals, ContractDtos.IssueContractInput request) {
		if (order.getStatus() != DomainTypes.OrderStatus.PENDING || meals.isEmpty()
				|| meals.stream().anyMatch(meal -> meal.getStatus() != DomainTypes.MealStatus.PLANNED)) {
			throw new BookingConflictException("Chỉ nhận đơn đang chờ và mọi bữa chưa phục vụ.");
		}
		var policy = settings.currentSnapshot();
		var customer = order.getCustomer();
		return new ContractContent.Payload(customer.getName(), customer.getPhone(), customer.getContactAddress(),
				request.terms().strip(), policy, snapshots.capture(meals, policy.values(), request));
	}
}
