package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput;

final class WholeDongAllocation {
	private WholeDongAllocation() {
	}


	static List<AllocationInput> distribute(BigDecimal amount, Map<UUID, BigDecimal> weights) {
		var total = weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		if (total.signum() <= 0 || amount.compareTo(total) > 0) {
			throw new PaymentValidationException("Số tiền vượt phần nghĩa vụ còn lại.");
		}
		var whole = new HashMap<UUID, BigDecimal>();
		var remainder = new HashMap<UUID, BigDecimal>();
		weights.forEach((id, weight) -> {
			var exact = amount.multiply(weight).divide(total, 24, RoundingMode.DOWN);
			var value = exact.setScale(0, RoundingMode.DOWN);
			whole.put(id, value);
			remainder.put(id, exact.subtract(value));
		});
		int remaining = amount.subtract(whole.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
				.intValueExact();
		var order = whole.keySet().stream().sorted(Comparator.<UUID, BigDecimal>comparing(remainder::get).reversed()
				.thenComparing(Comparator.naturalOrder())).toList();
		for (int index = 0; index < remaining; index++) {
			whole.compute(order.get(index), (id, value) -> value.add(BigDecimal.ONE));
		}
		return whole.entrySet().stream().filter(entry -> entry.getValue().signum() > 0)
				.sorted(Map.Entry.comparingByKey()).map(entry -> new AllocationInput(entry.getKey(), entry.getValue()))
				.toList();
	}
}
