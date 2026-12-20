package mastercookvn.mastercookvn.staffing;

import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.util.HashMap;
import java.util.Set;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AssignmentQueries {
	private final AssignmentContext context;

	private final EntityManager entities;

	public AssignmentQueries(AssignmentContext context, EntityManager entities) {
		this.context = context;
		this.entities = entities;
	}


	public PageResponse<AssignmentView> list(AssignmentFilter filter, PageQuery input) {
		context.lock();
		if (filter.from() == null || filter.to() == null || filter.from().isAfter(filter.to())) {
			throw new BookingConflictException("Khoảng ngày phân công không hợp lệ.");
		}
		var page = PageQueries.toPageable(input, Sort.Order.asc("startsAt"), Set.of("startsAt"));
		String where = " where a.startsAt >= :from and a.startsAt < :to";
		var args = new HashMap<String, Object>();
		args.put("from", BusinessClock.startOf(filter.from()));
		args.put("to", BusinessClock.startOf(filter.to().plusDays(1)));
		if (filter.staffId() != null) {
			where += " and a.staff.id = :staff";
			args.put("staff", filter.staffId());
		}
		if (filter.mealId() != null) {
			where += " and a.meal.id = :meal";
			args.put("meal", filter.mealId());
		}
		if (filter.cancelled() != null) {
			where += filter.cancelled() ? " and a.status = 'CANCELLED'" : " and a.status <> 'CANCELLED'";
		}
		var count = entities.createQuery("select count(a) from StaffAssignment a" + where, Long.class);
		args.forEach(count::setParameter);
		long total = count.getSingleResult();
		String sort = page.getSort().stream().map(order -> "a." + order.getProperty() + " " + order.getDirection())
				.collect(java.util.stream.Collectors.joining(","));
		var rows = entities.createQuery("select a from StaffAssignment a" + where + " order by " + sort,
				StaffAssignment.class);
		args.forEach(rows::setParameter);
		var values = rows.setFirstResult(Math.toIntExact(page.getOffset())).setMaxResults(page.getPageSize())
				.getResultStream().map(AssignmentRecords::view).toList();
		int pages = Math.toIntExact((total + page.getPageSize() - 1) / page.getPageSize());
		return new PageResponse<>(values, page.getPageNumber(), page.getPageSize(), total, pages,
				page.getPageNumber() + 1 < pages);
	}
}
