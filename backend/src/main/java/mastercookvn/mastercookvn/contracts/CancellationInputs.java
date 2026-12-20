package mastercookvn.mastercookvn.contracts;

import java.time.OffsetDateTime;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationInputs {
	private final Validator validator;

	private final BusinessClock clock;

	public CancellationInputs(Validator validator, BusinessClock clock) {
		this.validator = validator;
		this.clock = clock;
	}


	public void validate(Object input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new BookingConflictException("Thông tin yêu cầu hủy không hợp lệ.");
		}
	}


	public OffsetDateTime now() {
		return clock.now().withOffsetSameInstant(java.time.ZoneOffset.UTC);
	}
}
