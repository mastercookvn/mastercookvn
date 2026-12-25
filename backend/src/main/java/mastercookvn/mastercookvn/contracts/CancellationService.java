package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationService {
	private final CancellationContext context;

	private final CancellationCalculation calculation;

	private final CancellationRecords records;

	private final CancellationInputs inputs;

	public CancellationService(CancellationContext context, CancellationCalculation calculation,
			CancellationRecords records, CancellationInputs inputs) {
		this.context = context;
		this.calculation = calculation;
		this.records = records;
		this.inputs = inputs;
	}


	public CancellationView request(UUID orderId, UUID key, CancellationInput input) {
		inputs.validate(input);
		var order = context.order(orderId, false);
		var command = records.command(context.actor().getId(), key, "REQUEST", List.of(orderId, input));
		var existing = records.replay(command);
		if (existing != null) {
			return records.read(existing);
		}
		var timing = CancellationCalculation.Timing.builder().requestedAt(inputs.now()).charge(BigDecimal.ZERO).build();
		var draft = calculation.calculate(order, input, timing);
		var value = records.save(CancellationRecords.Submission.builder().order(orderId).reason(input.reason())
				.timing(timing).draft(draft).command(command).build());
		return draft.states().stream().allMatch(state -> state.paid().signum() == 0)
				? records.apply(value, command.actor())
				: value;
	}


	public CancellationView confirm(UUID requestId, UUID key) {
		var value = records.read(requestId);
		var order = context.order(value.orderId(), false);
		var command = records.command(context.actor().getId(), key, "CONFIRM", requestId);
		records.replay(command);
		value = records.read(requestId);
		if (!value.confirmed()) {
			if (!value.expiresAt().isAfter(inputs.now())) {
				throw new BookingConflictException("Yêu cầu đã hết 15 phút; hãy tạo yêu cầu hủy mới.");
			}
			var input = new CancellationInput(value.meals().stream().map(MealCancellationView::mealId).toList(),
					value.reason());
			var timing = CancellationCalculation.Timing.builder().requestedAt(value.requestedAt())
					.charge(BigDecimal.ZERO).build();
			var draft = calculation.calculate(order, input, timing);
			if (!value.contentVersion().equals(records.version(draft))) {
				throw new BookingConflictException("Số tiền hoặc trạng thái bữa đã thay đổi; hãy tạo yêu cầu hủy mới.");
			}
			value = records.apply(value, command.actor());
		}
		records.link(command, requestId);
		return value;
	}


	public PageResponse<CancellationView> list(UUID order, PageQuery page) {
		context.order(order, true);
		return records.list(order, page);
	}


	public MealCancellationView noShow(UUID meal, UUID key, NoShowInput input) {
		inputs.validate(input);
		if (input.agreedAdditionalCharge().signum() > 0
				&& (input.agreementNotes() == null || input.agreementNotes().isBlank())) {
			throw new BookingConflictException("Thu thêm phải có nội dung thỏa thuận, không thu lại tiền món.");
		}
		var order = context.noShow(meal);
		var command = records.command(context.actor().getId(), key, "NO_SHOW", List.of(meal, input));
		var existing = records.replay(command);
		if (existing != null) {
			return records.read(existing).meals().getFirst();
		}
		var timing = CancellationCalculation.Timing.builder().requestedAt(inputs.now()).noShow(true)
				.charge(input.agreedAdditionalCharge()).notes(input.agreementNotes()).build();
		var draft = calculation.calculate(order, new CancellationInput(List.of(meal), input.reason()), timing);
		var value = records.save(CancellationRecords.Submission.builder().order(order.getId()).reason(input.reason())
				.timing(timing).draft(draft).command(command).build());
		return records.apply(value, command.actor()).meals().getFirst();
	}
}
