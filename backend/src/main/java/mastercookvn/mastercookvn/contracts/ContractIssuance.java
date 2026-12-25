package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.ResourceAvailability;
import mastercookvn.mastercookvn.booking.ResourceHoldExpiry;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class ContractIssuance {
	private final ContractDrafts drafts;

	private final ContractIssuanceRecords records;

	private final ContractContent content;

	private final ContractIssuanceContext context;

	public ContractIssuance(ContractDrafts drafts, ContractIssuanceRecords records, ContractContent content,
			ContractIssuanceContext context) {
		this.drafts = drafts;
		this.records = records;
		this.content = content;
		this.context = context;
	}


	@Transactional(readOnly = true)
	public ContractView preview(UUID orderId, IssueContractInput input) {
		context.requireConsultant();
		drafts.validate(input);
		var order = drafts.order(orderId);
		return content.view(order, drafts.capture(order, drafts.meals(orderId), input), context.now());
	}


	@Transactional
	public ContractView acceptAndIssue(UUID orderId, UUID key, IssueContractInput input) {
		context.requireConsultant();
		drafts.validate(input);
		if (key == null) {
			throw new mastercookvn.mastercookvn.booking.InvalidBookingException(
					"Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		context.expire();
		var meals = records.lock(orderId);
		var request = new ContractIssuanceRecords.Request(context.actor(), key, orderId,
				content.fingerprint(orderId, input));
		var replay = records.replay(request);
		if (replay != null) {
			return replay;
		}
		var order = drafts.order(orderId);
		var payload = drafts.capture(order, meals, input);
		context.requireCapacity(orderId);
		var issued = records.save(request, content.view(order, payload, context.now()), payload);
		context.reserve(orderId, issued);
		order.setStatus(DomainTypes.OrderStatus.ACCEPTED);
		return issued;
	}
}
