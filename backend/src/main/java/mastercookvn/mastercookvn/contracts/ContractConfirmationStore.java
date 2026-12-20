package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractConfirmationStore {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	public ContractConfirmationStore(JdbcTemplate jdbc, BusinessClock clock) {
		this.jdbc = jdbc;
		this.clock = clock;
	}


	public void online(UUID id, Account actor, String version) {
		jdbc.update("""
				insert into document_confirmations(id,contract_id,method,confirmed_by_id,signer_name,
				signed_at,recorded_by_id,content_version)
				values (?,?,'ONLINE',?,?,?,?,?) on conflict (contract_id) do nothing
				""", UUID.randomUUID(), id, actor.getId(), actor.getDisplayName(), clock.now(), actor.getId(), version);
	}


	public void paper(UUID id, Account actor, ContractDtos.PaperConfirmation input) {
		if (input.signedAt().isAfter(clock.now())) {
			throw new BookingConflictException("Thời điểm ký không được ở tương lai.");
		}
		jdbc.update("""
				insert into document_confirmations(id,contract_id,method,signer_name,signed_at,
				recorded_by_id,signed_attachment_id,content_version)
				values (?,?,'PAPER',?,?,?,?,?) on conflict (contract_id) do nothing
				""", UUID.randomUUID(), id, input.signerName().strip(), input.signedAt(), actor.getId(),
				input.signedAttachmentId(), input.contentVersion());
	}
}
