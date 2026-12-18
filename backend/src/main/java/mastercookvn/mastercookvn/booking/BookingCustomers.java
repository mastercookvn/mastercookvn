package mastercookvn.mastercookvn.booking;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class BookingCustomers {
	private final CustomerRepository customers;

	public BookingCustomers(CustomerRepository customers) {
		this.customers = customers;
	}


	public Customer link(OnBehalfOrderInput input) {
		String phone = AccountIdentityPolicy.normalizePhone(input.customerPhone());
		String name = AccountIdentityPolicy.normalizeName(input.customerName());
		Customer existing = customers.findForRegistration(phone).orElse(null);
		if (existing == null && input.confirmedCustomerId() != null) {
			throw new BookingConflictException("Hồ sơ khách hàng xác nhận không khớp số điện thoại.");
		}
		boolean inserted = false;
		if (existing == null) {
			inserted = customers.insertIfAbsent(UUID.randomUUID(), name, phone) == 1;
			existing = customers.findForRegistration(phone)
					.orElseThrow(() -> new IllegalStateException("Customer insert did not produce a profile"));
		}
		verifyExisting(existing, name, input.confirmedCustomerId());
		if (inserted) {
			existing.setContactAddress(input.contactAddress());
		}
		return existing;
	}


	private static void verifyExisting(Customer existing, String name, UUID confirmedCustomerId) {
		if (confirmedCustomerId != null && !confirmedCustomerId.equals(existing.getId())) {
			throw new BookingConflictException("Hồ sơ khách hàng xác nhận không khớp số điện thoại.");
		}
		if (!AccountIdentityPolicy.normalizeName(existing.getName()).equalsIgnoreCase(name)
				&& !existing.getId().equals(confirmedCustomerId)) {
			throw new BookingConflictException("Số điện thoại đã có hồ sơ khác tên; cần xác nhận khách hàng hiện có.");
		}
	}
}
