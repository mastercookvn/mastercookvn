package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Builder;

@Builder
public record CancellationFacts(OffsetDateTime requestedAt, OffsetDateTime startsAt, BigDecimal requiredDeposit,
		BigDecimal remainingAllocatedPaid, boolean noShow, BigDecimal agreedAdditionalCharge, String agreementNotes) {
}
