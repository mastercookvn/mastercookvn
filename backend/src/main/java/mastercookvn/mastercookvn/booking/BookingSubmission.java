package mastercookvn.mastercookvn.booking;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingSubmission {
	private final BookingAccess access;

	private final BookingRequests requests;

	private final BookingCustomers customers;

	private final BookingOrderWriter writer;

	public BookingSubmission(BookingAccess access, BookingRequests requests, BookingCustomers customers,
			BookingOrderWriter writer) {
		this.access = access;
		this.requests = requests;
		this.customers = customers;
		this.writer = writer;
	}


	public UUID customer(UUID key, CustomerOrderInput input) {
		access.require(Role.CUSTOMER);
		var actor = access.actor();
		UUID replay = requests.claim(actor.getId(), key, input);
		if (replay != null) {
			return replay;
		}
		var prepared = writer.prepare(input.meals());
		var order = writer.save(
				new BookingOrderWriter.Submission(actor, access.customer(), OrderChannel.ONLINE, input.notes()),
				prepared);
		requests.complete(actor.getId(), key, order.getId());
		return order.getId();
	}


	public UUID onBehalf(UUID key, OnBehalfOrderInput input) {
		access.require(Role.CONSULTANT);
		var actor = access.actor();
		UUID replay = requests.claim(actor.getId(), key, input);
		if (replay != null) {
			return replay;
		}
		var prepared = writer.prepare(input.meals());
		var customer = customers.link(input);
		var order = writer.save(
				new BookingOrderWriter.Submission(actor, customer, OrderChannel.ON_BEHALF, input.notes()), prepared);
		requests.complete(actor.getId(), key, order.getId());
		return order.getId();
	}
}
