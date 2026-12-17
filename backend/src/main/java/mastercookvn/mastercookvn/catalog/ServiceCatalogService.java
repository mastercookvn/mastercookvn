package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;

@Lazy
@org.springframework.stereotype.Service
@Profile("!api-review")
public class ServiceCatalogService {
	private static final Set<String> SORT_FIELDS = Set.of("name", "unitPrice");

	private final ServiceRepository services;

	public ServiceCatalogService(ServiceRepository services) {
		this.services = services;
	}


	public PageResponse<ServiceView> services(String q, Boolean active, PageQuery page) {
		var pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), SORT_FIELDS);
		var found = services.search(SearchPatterns.contains(q), CatalogVisibility.visibleState(active), pageable);
		return PageQueries.toResponse(found, ServiceCatalogService::view);
	}


	public ServiceView createService(ServiceInput request) {
		Service service = new Service();
		apply(service, request);
		return view(services.save(service));
	}


	public ServiceView updateService(UUID serviceId, ServiceInput request) {
		Service service = services.findById(serviceId).orElseThrow(ServiceNotFoundException::new);
		apply(service, request);
		return view(services.save(service));
	}


	private static void apply(Service service, ServiceInput request) {
		service.setName(request.name().strip());
		service.setDescription(request.description() == null || request.description().isBlank()
				? null
				: request.description().strip());
		service.setUnit(request.unit().strip());
		service.setUnitPrice(request.unitPrice());
		service.setActive(request.active());
	}


	private static ServiceView view(Service service) {
		return new ServiceView(service.getId(), service.getName(), service.getDescription(), service.getUnit(),
				service.getUnitPrice(), service.isActive());
	}
}
