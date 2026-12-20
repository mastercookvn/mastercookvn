package mastercookvn.mastercookvn.contracts;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumQueries {
	private final JdbcTemplate jdbc;

	private final AddendumStore store;

	private final AddendumContext context;

	public AddendumQueries(JdbcTemplate jdbc, AddendumStore store, AddendumContext context) {
		this.jdbc = jdbc;
		this.store = store;
		this.context = context;
	}


	public ContractDtos.AddendumView read(UUID id) {
		var value = store.read(id);
		context.readable(value.contractId());
		return store.read(id);
	}


	public PageResponse<ContractDtos.AddendumView> list(Filter filter, PageQuery input) {
		context.readable(filter.contract());
		var page = PageQueries.toPageable(input, org.springframework.data.domain.Sort.Order.desc("createdAt"),
				java.util.Set.of("createdAt", "number"));
		String where = " where contract_id = ?";
		var args = new ArrayList<Object>(List.of(filter.contract()));
		if (filter.meal() != null) {
			where += " and meal_id = ?";
			args.add(filter.meal());
		}
		if (filter.status() != null) {
			where += " and status = ?";
			args.add(filter.status().name());
		}
		Long total = jdbc.queryForObject("select count(*) from addenda" + where, Long.class, args.toArray());
		var columns = Map.of("createdAt", "created_at", "number", "number", "id", "id");
		String order = page.getSort().stream().map(sort -> columns.get(sort.getProperty()) + " " + sort.getDirection())
				.collect(java.util.stream.Collectors.joining(","));
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var result = jdbc.queryForList("select id from addenda" + where + " order by " + order + " limit ? offset ?",
				UUID.class, args.toArray()).stream().map(store::read).toList();
		int pages = (int) ((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(result, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}

	public record Filter(UUID contract, UUID meal, AddendumStatus status) {
	}
}
