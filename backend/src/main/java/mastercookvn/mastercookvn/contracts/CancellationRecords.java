package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.Builder;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationRecords {
	private final CancellationRequestRepository requests;

	private final CancellationEffects effects;

	private final JdbcTemplate jdbc;

	private final SettlementReconciliation settlements;

	public CancellationRecords(CancellationRequestRepository requests, CancellationEffects effects, JdbcTemplate jdbc,
			SettlementReconciliation settlements) {
		this.requests = requests;
		this.effects = effects;
		this.jdbc = jdbc;
		this.settlements = settlements;
	}


	public CancellationRequestRepository.Command command(UUID actor, UUID key, String kind, Object payload) {
		return CancellationRequestRepository.Command.builder().actor(actor).key(key).kind(kind)
				.fingerprint(requests.fingerprint(payload)).build();
	}


	public UUID replay(CancellationRequestRepository.Command command) {
		return requests.replay(command);
	}


	public void link(CancellationRequestRepository.Command command, UUID id) {
		requests.link(command, id);
	}


	public String version(CancellationCalculation.Draft draft) {
		return requests.fingerprint(List.of(draft.states(), draft.status()));
	}


	public CancellationView save(Submission input) {
		var value = CancellationView.builder().id(UUID.randomUUID()).orderId(input.order())
				.recordedById(input.command().actor()).reason(input.reason().strip())
				.requestedAt(input.timing().requestedAt()).expiresAt(input.timing().requestedAt().plusMinutes(15))
				.contentVersion(version(input.draft())).meals(input.draft().meals())
				.totalRefund(input.draft().meals().stream().map(MealCancellationView::refundAmount)
						.reduce(BigDecimal.ZERO, BigDecimal::add))
				.totalRetained(input.draft().meals().stream().map(MealCancellationView::retainedAmount)
						.reduce(BigDecimal.ZERO, BigDecimal::add))
				.build();
		requests.save(value);
		requests.link(input.command(), value.id());
		return value;
	}


	public CancellationView read(UUID id) {
		return requests.read(id).view();
	}


	public CancellationView apply(CancellationView value, UUID actor) {
		effects.apply(value, actor);
		jdbc.queryForList("select id from contracts where order_id = ?", UUID.class, value.orderId())
				.forEach(settlements::contract);
		return read(value.id());
	}


	public PageResponse<CancellationView> list(UUID order, PageQuery input) {
		var page = PageQueries.toPageable(input, org.springframework.data.domain.Sort.Order.desc("requestedAt"),
				Set.of("requestedAt"));
		Long total = jdbc.queryForObject("select count(*) from cancellation_requests where order_id = ?", Long.class,
				order);
		var columns = Map.of("requestedAt", "requested_at", "id", "id");
		var sort = page.getSort().stream().map(item -> columns.get(item.getProperty()) + " " + item.getDirection())
				.collect(java.util.stream.Collectors.joining(","));
		var values = jdbc
				.queryForList("select id from cancellation_requests where order_id = ? order by " + sort
						+ " limit ? offset ?", UUID.class, order, page.getPageSize(), page.getOffset())
				.stream().map(this::read).toList();
		int pages = (int) ((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(values, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}

	@Builder
	public record Submission(UUID order, String reason, CancellationCalculation.Timing timing,
			CancellationCalculation.Draft draft, CancellationRequestRepository.Command command) {
	}
}
