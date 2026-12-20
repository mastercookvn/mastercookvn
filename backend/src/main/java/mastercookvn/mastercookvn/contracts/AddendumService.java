package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumService {
	private final AddendumProposals proposals;

	private final AddendumQueries queries;

	private final AddendumCommands commands;

	public AddendumService(AddendumProposals proposals, AddendumQueries queries, AddendumCommands commands) {
		this.proposals = proposals;
		this.queries = queries;
		this.commands = commands;
	}


	public AddendumView preview(UUID meal, AddendumInput input) {
		return proposals.preview(meal, input);
	}


	public AddendumView create(UUID meal, UUID key, AddendumInput input) {
		return proposals.create(meal, key, input);
	}


	public AddendumView read(UUID id) {
		return queries.read(id);
	}


	public PageResponse<AddendumView> list(UUID contract, UUID meal, AddendumStatus status, PageQuery page) {
		return queries.list(new AddendumQueries.Filter(contract, meal, status), page);
	}


	public AddendumView online(UUID id, OnlineConfirmation input) {
		return commands.online(id, input);
	}


	public AddendumView paper(UUID id, PaperConfirmation input) {
		return commands.paper(id, input);
	}


	public AddendumView cancel(UUID id) {
		return commands.cancel(id);
	}
}
