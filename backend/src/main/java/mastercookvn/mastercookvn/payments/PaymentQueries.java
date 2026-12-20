package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PaymentQueries {
	private final ContractWorkflowRecords contracts;

	private final JdbcTemplate jdbc;

	private final PaymentReadModels views;

	public PaymentQueries(ContractWorkflowRecords contracts, JdbcTemplate jdbc, PaymentReadModels views) {
		this.contracts = contracts;
		this.jdbc = jdbc;
		this.views = views;
	}


	public PageResponse<PaymentView> transactions(PaymentFilter filter, PageQuery page) {
		contracts.readable(filter.contractId());
		var pageable = PageQueries.toPageable(page, Sort.Order.desc("occurred_at"),
				Map.of("occurredAt", "occurred_at", "amount", "amount"));
		if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
			throw new PaymentValidationException("Ngày bắt đầu không được sau ngày kết thúc.");
		}
		var where = new StringBuilder(" where contract_id = ?");
		var parameters = new ArrayList<Object>();
		parameters.add(filter.contractId());
		if (filter.kind() != null) {
			where.append(" and type = ?");
			parameters.add(filter.kind().name());
		}
		if (filter.status() != null) {
			where.append(" and status = ?");
			parameters.add(filter.status().name());
		}
		if (filter.from() != null) {
			where.append(" and occurred_at >= ?");
			parameters.add(BusinessClock.startOf(filter.from()));
		}
		if (filter.to() != null) {
			where.append(" and occurred_at < ?");
			parameters.add(BusinessClock.startOf(filter.to().plusDays(1)));
		}
		long total = jdbc.queryForObject("select count(*) from payment_transactions" + where, Long.class,
				parameters.toArray());
		var sorting = pageable.getSort().stream().map(order -> order.getProperty() + " " + order.getDirection().name())
				.collect(Collectors.joining(","));
		parameters.add(pageable.getPageSize());
		parameters.add(pageable.getOffset());
		var ids = jdbc.query(
				"select id from payment_transactions" + where + " order by " + sorting + " limit ? offset ?",
				(row, index) -> row.getObject("id", UUID.class), parameters.toArray());
		int pages = Math.toIntExact((total + pageable.getPageSize() - 1) / pageable.getPageSize());
		return new PageResponse<>(ids.stream().map(views::view).toList(), pageable.getPageNumber(),
				pageable.getPageSize(), total, pages, pageable.getPageNumber() + 1 < pages);
	}
}
