package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumProposals {
	private final AddendumContext context;

	private final AddendumStore store;

	private final AddendumDrafts drafts;

	private final AddendumCapacity capacity;

	public AddendumProposals(AddendumContext context, AddendumStore store, AddendumDrafts drafts,
			AddendumCapacity capacity) {
		this.context = context;
		this.store = store;
		this.drafts = drafts;
		this.capacity = capacity;
	}


	public AddendumView preview(UUID meal, AddendumInput input) {
		var contract = context.meal(meal);
		return preview(contract, meal, input);
	}


	public AddendumView create(UUID meal, UUID key, AddendumInput input) {
		if (key == null) {
			throw new BookingConflictException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		var contract = context.meal(meal);
		var request = new AddendumStore.Request(context.actor(), key, meal, input);
		var replay = store.replay(request);
		if (replay != null) {
			return store.read(replay);
		}
		var preview = preview(contract, meal, input);
		return store.create(preview, request, context.now());
	}


	private AddendumView preview(Contract contract, UUID meal, AddendumInput input) {
		var value = store.preview(contract, meal, drafts.prepare(contract, meal, input));
		if (value.after().servingTables() > value.before().servingTables()) {
			capacity.check(contract, meal, value.after());
		}
		return value;
	}

}
