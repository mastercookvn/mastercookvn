package mastercookvn.mastercookvn.persistence;

import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageQueries {
	private static final int DEFAULT_PAGE = 0;

	private static final int DEFAULT_SIZE = 20;

	private static final String TIE_BREAKER = "id";

	private PageQueries() {
	}


	public static Pageable toPageable(PageQuery query, Sort.Order defaultOrder, Set<String> sortableFields) {
		int page = query.page() == null ? DEFAULT_PAGE : query.page();
		int size = query.size() == null ? DEFAULT_SIZE : query.size();
		Sort.Order order = query.sort() == null || query.sort().isBlank()
				? defaultOrder
				: parseOrder(query.sort(), sortableFields);
		return PageRequest.of(page, size, Sort.by(order, Sort.Order.asc(TIE_BREAKER)));
	}


	public static <E, V> PageResponse<V> toResponse(Page<E> page, Function<E, V> mapper) {
		return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
				page.getTotalElements(), page.getTotalPages(), page.hasNext());
	}


	private static Sort.Order parseOrder(String sort, Set<String> sortableFields) {
		String[] parts = sort.split(",", -1);
		String field = parts[0].strip();
		if (parts.length > 2 || !sortableFields.contains(field)) {
			throw new InvalidSortException();
		}
		if (parts.length == 1) {
			return Sort.Order.asc(field);
		}
		return switch (parts[1].strip().toLowerCase(Locale.ROOT)) {
			case "asc" -> Sort.Order.asc(field);
			case "desc" -> Sort.Order.desc(field);
			default -> throw new InvalidSortException();
		};
	}
}
