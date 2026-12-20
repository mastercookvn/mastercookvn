package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractContent;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractView;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PaymentAllocationPolicy {
	private final JdbcTemplate jdbc;

	private final ContractContent content;

	private final MealObligations obligations;

	public PaymentAllocationPolicy(JdbcTemplate jdbc, ContractContent content, MealObligations obligations) {
		this.jdbc = jdbc;
		this.content = content;
		this.obligations = obligations;
	}


	public List<AllocationView> classify(Contract contract, ManualPaymentInput input) {
		var snapshot = content.decode(contract.getContentSnapshot());
		requireDepositLimit(contract, input.amount());
		var total = input.allocations().stream().map(AllocationInput::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (total.compareTo(input.amount()) != 0) {
			throw new PaymentValidationException("Tổng phân bổ phải bằng số tiền thu.");
		}
		var required = requiredByMeal(snapshot);
		var seen = new HashSet<UUID>();
		var result = new ArrayList<AllocationView>();
		for (var allocation : input.allocations()) {
			if (!seen.add(allocation.mealId()) || !required.containsKey(allocation.mealId())) {
				throw new PaymentValidationException("Bữa phân bổ phải thuộc hợp đồng và không được trùng.");
			}
			result.add(classifyMeal(contract, snapshot, allocation, required.get(allocation.mealId())));
		}
		return List.copyOf(result);
	}


	private AllocationView classifyMeal(Contract contract, ContractView snapshot, AllocationInput allocation,
			BigDecimal required) {
		var received = received(allocation.mealId());
		var price = obligations.receivable(allocation.mealId());
		if (!late(contract, allocation.mealId()) && received.add(allocation.amount()).compareTo(price) > 0) {
			throw new PaymentValidationException("Số thu vượt nghĩa vụ của bữa.");
		}
		var deposit = obligations.required(allocation.mealId(), required).subtract(received).max(BigDecimal.ZERO)
				.min(allocation.amount());
		return new AllocationView(allocation.mealId(), allocation.amount(), deposit,
				allocation.amount().subtract(deposit));
	}


	public boolean late(Contract contract, UUID meal) {
		return contract.getStatus() == ContractStatus.EXPIRED || contract.getStatus() == ContractStatus.CANCELLED
				|| contract.getStatus() == ContractStatus.COMPLETED
				|| "CANCELLED".equals(jdbc.queryForObject("select status from meals where id = ?", String.class, meal));
	}


	private void requireDepositLimit(Contract contract, BigDecimal amount) {
		if (contract.getStatus() != ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT) {
			return;
		}
		var maximum = content.payload(contract.getContentSnapshot()).settings().values().maximumDepositRate()
				.multiply(contract.getTotalValue()).setScale(0, RoundingMode.DOWN);
		BigDecimal paid = jdbc.queryForObject("""
				select coalesce(sum(amount),0) from payment_transactions
				where contract_id = ? and type = 'PAYMENT' and status = 'SUCCEEDED'
				""", BigDecimal.class, contract.getId());
		if (paid.add(amount).compareTo(maximum) > 0) {
			throw new PaymentValidationException("Tổng cọc vượt tỷ lệ tối đa của hợp đồng.");
		}
	}


	public Map<UUID, BigDecimal> requiredByMeal(ContractView snapshot) {
		var required = new HashMap<UUID, BigDecimal>();
		var remainders = new HashMap<UUID, BigDecimal>();
		for (var meal : snapshot.issuedMeals()) {
			if (snapshot.originalTotalValue().signum() == 0) {
				required.put(meal.mealId(), BigDecimal.ZERO);
				remainders.put(meal.mealId(), BigDecimal.ZERO);
				continue;
			}
			BigDecimal exact = snapshot.requiredDeposit().multiply(meal.price().total())
					.divide(snapshot.originalTotalValue(), 24, RoundingMode.HALF_UP);
			var whole = exact.setScale(0, RoundingMode.DOWN);
			required.put(meal.mealId(), whole);
			remainders.put(meal.mealId(), exact.subtract(whole));
		}
		int remaining = snapshot.requiredDeposit()
				.subtract(required.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).intValueExact();
		var ordered = required.keySet().stream().sorted(Comparator.<UUID, BigDecimal>comparing(remainders::get)
				.reversed().thenComparing(Comparator.naturalOrder())).toList();
		for (int index = 0; index < remaining; index++) {
			required.compute(ordered.get(index), (id, amount) -> amount.add(BigDecimal.ONE));
		}
		return required;
	}


	public boolean depositsCovered(Contract contract) {
		return requiredByMeal(content.decode(contract.getContentSnapshot())).entrySet().stream()
				.allMatch(entry -> received(entry.getKey()).compareTo(entry.getValue()) >= 0);
	}


	public BigDecimal received(UUID meal) {
		return jdbc.queryForObject("""
				select coalesce(sum(case when t.type = 'PAYMENT' then a.amount else -a.amount end),0)
				from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				where a.meal_id = ? and t.status = 'SUCCEEDED'
				""", BigDecimal.class, meal);
	}


	public FundingPosition position(UUID meal, BigDecimal originalRequired) {
		return new FundingPosition(obligations.required(meal, originalRequired), obligations.receivable(meal));
	}

	public record FundingPosition(BigDecimal required, BigDecimal receivable) {
	}
}
