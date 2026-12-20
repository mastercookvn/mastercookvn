package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.Builder;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.settings.SettingsService;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsView;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationCalculation {
	private final CancellationFactsLoader facts;

	private final CancellationPolicy policy;

	private final ContractContent content;

	private final SettingsService settings;

	public CancellationCalculation(CancellationFactsLoader facts, CancellationPolicy policy, ContractContent content,
			SettingsService settings) {
		this.facts = facts;
		this.policy = policy;
		this.content = content;
		this.settings = settings;
	}


	public Draft calculate(Order order, CancellationInput input, Timing timing) {
		var contract = facts.contract(order.getId());
		var all = facts.meals(order.getId());
		Set<UUID> selected = selected(all, input);
		if (contract == null && (selected.size() != all.size() || !order.getStatus().name().equals("PENDING"))) {
			throw new BookingConflictException("Đơn chưa có hợp đồng chỉ được rút toàn bộ khi đang chờ.");
		}
		BusinessSettingsView snapshot = contract == null
				? settings.currentSnapshot()
				: content.payload(contract.getContentSnapshot()).settings();
		var states = all.stream().filter(meal -> selected.contains(meal.getId()))
				.map(meal -> facts.state(meal, snapshot)).toList();
		var results = states.stream().map(state -> calculateMeal(state, snapshot, timing)).toList();
		String status = contract == null ? "NO_CONTRACT" : contract.getStatus().name();
		return new Draft(results, states, status + ":" + order.getStatus().name());
	}


	private static Set<UUID> selected(List<Meal> all, CancellationInput input) {
		Set<UUID> result = new HashSet<>(input.mealIds());
		if (result.size() != input.mealIds().size() || result.isEmpty()
				|| !all.stream().map(Meal::getId).toList().containsAll(result)) {
			throw new BookingConflictException("Danh sách bữa phải thuộc cùng đơn và không trùng.");
		}
		return result;
	}


	private MealCancellationView calculateMeal(CancellationFactsLoader.State state, BusinessSettingsView snapshot,
			Timing timing) {
		if (!Set.of("PLANNED", "CONFIRMED", "PREPARING").contains(state.status())) {
			throw new BookingConflictException("Bữa đã phục vụ hoặc đã hủy không thể hủy lại.");
		}
		if (timing.noShow() && state.startsAt().isAfter(timing.requestedAt())) {
			throw new BookingConflictException("Chỉ ghi khách vắng mặt từ giờ bắt đầu bữa.");
		}
		return policy.calculate(state.mealId(),
				CancellationFacts.builder().requestedAt(timing.requestedAt()).startsAt(state.startsAt())
						.requiredDeposit(state.requiredDeposit()).remainingAllocatedPaid(state.paid())
						.noShow(timing.noShow()).agreedAdditionalCharge(timing.charge()).agreementNotes(timing.notes())
						.build(),
				snapshot);
	}

	public record Draft(List<MealCancellationView> meals, List<CancellationFactsLoader.State> states, String status) {
	}

	@Builder
	public record Timing(OffsetDateTime requestedAt, boolean noShow, BigDecimal charge, String notes) {
	}
}
