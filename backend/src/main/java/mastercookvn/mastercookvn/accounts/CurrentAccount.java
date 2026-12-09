package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.UUID;

public interface CurrentAccount {
	Optional<UUID> accountId();


	UUID requireAccountId();
}
