package mastercookvn.mastercookvn.contracts;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CancellationRequest(ContractDtos.CancellationView view, OffsetDateTime confirmedAt, UUID confirmedBy) {
}
