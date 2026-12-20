package mastercookvn.mastercookvn.payments;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.booking.ResourceHoldExpiry;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class RefundDue {
	private final RefundContext context;

	private final ResourceHoldExpiry expiry;

	private final JdbcTemplate jdbc;

	public RefundDue(RefundContext context, ResourceHoldExpiry expiry, JdbcTemplate jdbc) {
		this.context = context;
		this.expiry = expiry;
		this.jdbc = jdbc;
	}


	public PageResponse<PaymentDtos.RefundDueView> list(UUID contract, PageQuery input) {
		context.authorize();
		expiry.expire();
		if (contract != null) {
			context.lock(contract);
		}
		var page = PageQueries.toPageable(input, Sort.Order.asc("contract_id"),
				Map.of("contractId", "contract_id", "outstandingRefund", "outstanding_refund", "id", "meal_id"));
		var args = new ArrayList<Object>();
		String where = " where outstanding_refund > 0";
		if (contract != null) {
			where += " and contract_id = ?";
			args.add(contract);
		}
		Long total = jdbc.queryForObject(RefundBalances.BALANCES + "select count(*) from refund_balances" + where,
				Long.class, args.toArray());
		var sort = page.getSort().stream().map(order -> order.getProperty() + " " + order.getDirection())
				.collect(Collectors.joining(","));
		args.add(page.getPageSize());
		args.add(page.getOffset());
		var rows = jdbc.query(
				RefundBalances.BALANCES + "select * from refund_balances" + where + " order by " + sort
						+ " limit ? offset ?",
				(row, index) -> new PaymentDtos.RefundDueView(row.getObject("contract_id", UUID.class),
						row.getObject("meal_id", UUID.class), row.getString("customer_name"),
						row.getString("customer_phone"), row.getBigDecimal("outstanding_refund"),
						row.getString("reason")),
				args.toArray());
		int pages = Math.toIntExact((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(rows, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}
}
