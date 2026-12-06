package mastercookvn.mastercookvn.persistence;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.InvalidSortException;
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
		return toPageable(query, defaultOrder,
				sortableFields.stream().collect(Collectors.toMap(Function.identity(), Function.identity())));
	}


	public static Pageable toPageable(PageQuery query, Sort.Order defaultOrder,
			Map<String, String> propertiesBySortField) {
		int page = query.page() == null ? DEFAULT_PAGE : query.page();
		int size = query.size() == null ? DEFAULT_SIZE : query.size();
		Sort.Order order = query.sort() == null || query.sort().isBlank()
				? defaultOrder
				: parseOrder(query.sort(), propertiesBySortField);
		return PageRequest.of(page, size, Sort.by(order, Sort.Order.asc(TIE_BREAKER)));
	}


	public static <E, V> PageResponse<V> toResponse(Page<E> page, Function<E, V> mapper) {
		return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
				page.getTotalElements(), page.getTotalPages(), page.hasNext());
	}


	private static Sort.Order parseOrder(String sort, Map<String, String> propertiesBySortField) {
		String[] parts = sort.split(",", -1);
		String property = propertiesBySortField.get(parts[0].strip());
		if (parts.length > 2 || property == null) {
			throw new InvalidSortException();
		}
		if (parts.length == 1) {
			return Sort.Order.asc(property);
		}
		return switch (parts[1].strip().toLowerCase(Locale.ROOT)) {
			case "asc" -> Sort.Order.asc(property);
			case "desc" -> Sort.Order.desc(property);
			default -> throw new InvalidSortException();
		};
	}
}
