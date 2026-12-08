package mastercookvn.mastercookvn.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.InvalidSortException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageQueriesTest {
	private static final Set<String> SORTABLE_FIELDS = Set.of("sortOrder", "name");

	private static final Sort.Order DEFAULT_ORDER = Sort.Order.asc("sortOrder");

	@Test
	void usesDefaultsAndStableTieBreakerWhenNothingIsRequested() {
		Pageable pageable = PageQueries.toPageable(new PageQuery(null, null, null), DEFAULT_ORDER, SORTABLE_FIELDS);

		assertThat(pageable.getPageNumber()).isZero();
		assertThat(pageable.getPageSize()).isEqualTo(20);
		assertThat(pageable.getSort()).containsExactly(Sort.Order.asc("sortOrder"), Sort.Order.asc("id"));
	}


	@Test
	void appliesRequestedPageAndSortDirection() {
		Pageable pageable = PageQueries.toPageable(new PageQuery(2, 50, "name,desc"), DEFAULT_ORDER, SORTABLE_FIELDS);

		assertThat(pageable.getPageNumber()).isEqualTo(2);
		assertThat(pageable.getPageSize()).isEqualTo(50);
		assertThat(pageable.getSort()).containsExactly(Sort.Order.desc("name"), Sort.Order.asc("id"));
	}


	@Test
	void sortsAscendingWhenDirectionIsOmitted() {
		Pageable pageable = PageQueries.toPageable(new PageQuery(null, null, "name"), DEFAULT_ORDER, SORTABLE_FIELDS);

		assertThat(pageable.getSort()).containsExactly(Sort.Order.asc("name"), Sort.Order.asc("id"));
	}


	@Test
	void rejectsFieldsOutsideTheEndpointWhitelist() {
		assertThatThrownBy(
				() -> PageQueries.toPageable(new PageQuery(null, null, "version,asc"), DEFAULT_ORDER, SORTABLE_FIELDS))
				.isInstanceOf(InvalidSortException.class);
	}


	@Test
	void rejectsUnknownDirectionsAndExtraParts() {
		assertThatThrownBy(
				() -> PageQueries.toPageable(new PageQuery(null, null, "name,up"), DEFAULT_ORDER, SORTABLE_FIELDS))
				.isInstanceOf(InvalidSortException.class);
		assertThatThrownBy(
				() -> PageQueries.toPageable(new PageQuery(null, null, "name,asc,x"), DEFAULT_ORDER, SORTABLE_FIELDS))
				.isInstanceOf(InvalidSortException.class);
	}


	@Test
	void translatesPublicSortFieldsToEntityProperties() {
		Pageable pageable = PageQueries.toPageable(new PageQuery(null, null, "dishId,desc"), Sort.Order.asc("id"),
				Map.of("dishId", "id"));

		assertThat(pageable.getSort()).containsExactly(Sort.Order.desc("id"), Sort.Order.asc("id"));
	}


	@Test
	void mapsPageContentAndMetadata() {
		var page = new PageImpl<>(List.of(1, 2), PageRequest.of(0, 2), 5);

		PageResponse<String> response = PageQueries.toResponse(page, number -> "item-" + number);

		assertThat(response.items()).containsExactly("item-1", "item-2");
		assertThat(response.page()).isZero();
		assertThat(response.size()).isEqualTo(2);
		assertThat(response.totalElements()).isEqualTo(5);
		assertThat(response.totalPages()).isEqualTo(3);
		assertThat(response.hasNext()).isTrue();
	}
}
