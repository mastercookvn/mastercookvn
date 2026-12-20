package mastercookvn.mastercookvn.equipment;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Account;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class EquipmentDraftAudit {
	private final EquipmentActors actors;

	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public EquipmentDraftAudit(EquipmentActors actors, JdbcTemplate jdbc, JsonMapper json) {
		this.actors = actors;
		this.jdbc = jdbc;
		this.json = json;
	}


	public Account actor() {
		return actors.current();
	}


	public void record(EquipmentDtos.IssueView view, String action) {
		jdbc.update(
				"""
						insert into equipment_issue_revisions(id,issue_id,revision,action,content_snapshot,recorded_by_id,recorded_at)
						select ?,?,coalesce(max(revision),0)+1,?,?,?,? from equipment_issue_revisions where issue_id = ?
						""",
				UUID.randomUUID(), view.id(), action, json.writeValueAsString(view), actor().getId(), actors.now(),
				view.id());
	}
}
