package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.List;
import mastercookvn.mastercookvn.api.ApiTypes.AddendumStatus;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.contracts.AddendumStore;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.payments.PaymentDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlineAddendumAllocation {
	private final AddendumStore addenda;

	private final JdbcTemplate jdbc;

	private final PaymentAllocationPolicy policy;

	public OnlineAddendumAllocation(AddendumStore addenda, JdbcTemplate jdbc, PaymentAllocationPolicy policy) {
		this.addenda = addenda;
		this.jdbc = jdbc;
		this.policy = policy;
	}


	public List<AllocationInput> allocate(Contract contract, OnlinePaymentInput input) {
		var value = addenda.read(input.addendumId());
		requireOwnership(contract, input, value);
		if (value.status() != AddendumStatus.PENDING && value.status() != AddendumStatus.AWAITING_EXTRA_DEPOSIT) {
			throw new PaymentValidationException("Phụ lục không còn chờ cọc bổ sung.");
		}
		var floor = jdbc.queryForObject("select funding_floor from addendum_versions where addendum_id = ?",
				BigDecimal.class, value.id());
		var missing = floor.subtract(policy.received(value.mealId())).max(BigDecimal.ZERO);
		if (input.amount().compareTo(missing) < 0) {
			throw new PaymentValidationException("Số tiền chưa đủ cọc bổ sung của phụ lục.");
		}
		var result = List.of(new AllocationInput(value.mealId(), input.amount()));
		policy.classify(contract, new ManualPaymentInput(input.amount(), ManualPaymentMethod.BANK_TRANSFER,
				contract.getIssuedAt(), "online-addendum-validation", null, result));
		return result;
	}


	private static void requireOwnership(Contract contract, OnlinePaymentInput input,
			mastercookvn.mastercookvn.contracts.ContractDtos.AddendumView value) {
		if (!value.contractId().equals(contract.getId())
				|| (input.mealId() != null && !input.mealId().equals(value.mealId()))) {
			throw new PaymentValidationException("Phụ lục và bữa phải thuộc đúng hợp đồng thanh toán.");
		}
	}
}
