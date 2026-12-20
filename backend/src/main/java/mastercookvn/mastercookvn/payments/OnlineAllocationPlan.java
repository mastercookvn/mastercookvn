package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractContent;
import mastercookvn.mastercookvn.payments.PaymentDtos.*;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlineAllocationPlan {
	private final ContractContent content;

	private final PaymentAllocationPolicy policy;

	private final OnlineAddendumAllocation addenda;

	public OnlineAllocationPlan(ContractContent content, PaymentAllocationPolicy policy,
			OnlineAddendumAllocation addenda) {
		this.content = content;
		this.policy = policy;
		this.addenda = addenda;
	}


	public List<AllocationInput> allocate(Contract contract, OnlinePaymentInput input) {
		if (input.addendumId() != null) {
			return addenda.allocate(contract, input);
		}
		var balances = balances(contract, input.mealId());
		var minimum = balances.values().stream().map(Balance::minimum).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (input.amount().compareTo(minimum) < 0) {
			throw new PaymentValidationException("Số tiền phải đủ phần cọc tối thiểu còn thiếu của các bữa đã chọn.");
		}
		var allocated = new HashMap<UUID, BigDecimal>();
		var weights = new HashMap<UUID, BigDecimal>();
		balances.forEach((meal, balance) -> {
			allocated.put(meal, balance.minimum());
			weights.put(meal, balance.remaining().subtract(balance.minimum()));
		});
		var extra = input.amount().subtract(minimum);
		if (extra.signum() > 0) {
			for (var item : WholeDongAllocation.distribute(extra, weights)) {
				allocated.merge(item.mealId(), item.amount(), BigDecimal::add);
			}
		}
		var result = allocated.entrySet().stream().filter(item -> item.getValue().signum() > 0)
				.sorted(Map.Entry.comparingByKey()).map(item -> new AllocationInput(item.getKey(), item.getValue()))
				.toList();
		policy.classify(contract, new ManualPaymentInput(input.amount(), ManualPaymentMethod.BANK_TRANSFER,
				contract.getIssuedAt(), "online-request-validation", null, result));
		return result;
	}


	private Map<UUID, Balance> balances(Contract contract, UUID selected) {
		var snapshot = content.decode(contract.getContentSnapshot());
		var required = policy.requiredByMeal(snapshot);
		var result = new HashMap<UUID, Balance>();
		for (var meal : snapshot.issuedMeals()) {
			if (selected != null && !selected.equals(meal.mealId())) {
				continue;
			}
			var received = policy.received(meal.mealId());
			var position = policy.position(meal.mealId(), required.get(meal.mealId()));
			var remaining = position.receivable().subtract(received).max(BigDecimal.ZERO);
			var minimum = contract.getStatus() == ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT
					? required.get(meal.mealId()).subtract(received).max(BigDecimal.ZERO)
					: BigDecimal.ZERO;
			result.put(meal.mealId(), new Balance(minimum, remaining));
		}
		return result;
	}


	public int validityMinutes(Contract contract) {
		return content.payload(contract.getContentSnapshot()).settings().values().qrValidityMinutes();
	}

	private record Balance(BigDecimal minimum, BigDecimal remaining) {
	}
}
