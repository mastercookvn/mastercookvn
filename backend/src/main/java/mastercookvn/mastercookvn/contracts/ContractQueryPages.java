package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.HashMap;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.ResourceHoldExpiry;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractQueryPages {
	private final EntityManager entities;

	private final ResourceHoldExpiry expiry;

	private final ContractBalances balances;

	public ContractQueryPages(EntityManager entities, ResourceHoldExpiry expiry, ContractBalances balances) {
		this.entities = entities;
		this.expiry = expiry;
		this.balances = balances;
	}


	public PageResponse<ContractSummary> search(Filter filter, PageQuery page) {
		var pageable = PageQueries.toPageable(page, Sort.Order.desc("issuedAt"), Set.of("issuedAt", "number"));
		expiry.expire();
		var clauses = new StringBuilder(" from Contract c where 1 = 1");
		var parameters = new HashMap<String, Object>();
		if (filter.status() != null) {
			clauses.append(" and c.status = :status");
			parameters.put("status",
					mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus.valueOf(filter.status().name()));
		}
		if (filter.orderId() != null) {
			clauses.append(" and c.order.id = :order");
			parameters.put("order", filter.orderId());
		}
		if (filter.customerId() != null) {
			clauses.append(" and c.order.customer.id = :customer");
			parameters.put("customer", filter.customerId());
		}
		if (filter.q() != null && !filter.q().isBlank()) {
			clauses.append("""
					 and (lower(c.number) like :q escape '\\' or lower(c.order.customer.name) like :q escape '\\'
					 or lower(c.order.customer.phone) like :q escape '\\')
					""");
			parameters.put("q", SearchPatterns.contains(filter.q()));
		}
		var count = entities.createQuery("select count(c)" + clauses, Long.class);
		parameters.forEach(count::setParameter);
		long total = count.getSingleResult();
		String sorting = pageable.getSort().stream()
				.map(order -> "c." + order.getProperty() + " " + order.getDirection().name())
				.collect(Collectors.joining(","));
		var query = entities.createQuery("select c" + clauses + " order by " + sorting, Contract.class);
		parameters.forEach(query::setParameter);
		var rows = query.setFirstResult(Math.toIntExact(pageable.getOffset())).setMaxResults(pageable.getPageSize())
				.getResultList().stream().map(contract -> {
					var view = balances.view(contract);
					return new ContractSummary(view.id(), view.number(), view.orderId(), view.customerId(),
							view.status(), view.currentTotalValue(), view.requiredDeposit(), view.paid(),
							view.refunded(), view.balance(), view.depositDeadline());
				}).toList();
		int pages = Math.toIntExact((total + pageable.getPageSize() - 1) / pageable.getPageSize());
		return new PageResponse<>(rows, pageable.getPageNumber(), pageable.getPageSize(), total, pages,
				pageable.getPageNumber() + 1 < pages);
	}

	public record Filter(ContractStatus status, UUID orderId, String q, UUID customerId) {
	}
}
