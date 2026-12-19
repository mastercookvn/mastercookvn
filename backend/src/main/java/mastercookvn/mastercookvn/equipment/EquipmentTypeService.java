package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentTypeService {
	private static final Set<String> TYPE_SORT_FIELDS = Set.of("name");

	private static final Set<String> DAMAGE_SORT_FIELDS = Set.of("occurredAt");

	private final EquipmentTypeRepository types;

	private final EquipmentDamageHandlingRepository damage;

	private final EquipmentActors actors;

	public EquipmentTypeService(EquipmentTypeRepository types, EquipmentDamageHandlingRepository damage,
			EquipmentActors actors) {
		this.types = types;
		this.damage = damage;
		this.actors = actors;
	}


	PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), TYPE_SORT_FIELDS);
		return PageQueries.toResponse(types.search(SearchPatterns.contains(q), active, pageable),
				EquipmentTypeService::view);
	}


	EquipmentTypeView createType(EquipmentTypeInput request) {
		actors.lockCapacity();
		EquipmentType type = new EquipmentType();
		apply(type, request);
		return view(types.save(type));
	}


	EquipmentTypeView updateType(UUID id, EquipmentTypeInput request) {
		actors.lockCapacity();
		EquipmentType type = types.findByIdForUpdate(id).orElseThrow(EquipmentTypeNotFoundException::new);
		apply(type, request);
		return view(types.save(type));
	}


	PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), TYPE_SORT_FIELDS);
		return PageQueries.toResponse(types.searchStock(SearchPatterns.contains(q), belowMinimum, pageable),
				type -> new EquipmentStockView(type.getId(), type.getName(), type.getUnit(), type.getOwned(),
						type.getReady(), type.getInUse(), type.getDamaged(), type.getMinimum(),
						type.getReady() < type.getMinimum()));
	}


	DamageHandlingView handleDamage(UUID typeId, UUID key, DamageHandlingInput request) {
		actors.lockCapacity();
		EquipmentType type = types.findByIdForUpdate(typeId).orElseThrow(EquipmentTypeNotFoundException::new);
		Optional<EquipmentDamageHandling> replay = damage.findByIdempotencyKey(key);
		if (replay.isPresent()) {
			return damageView(replay.get());
		}
		if (request.quantity() > type.getDamaged()) {
			throw new DamageQuantityExceededException();
		}
		type.setDamaged(type.getDamaged() - request.quantity());
		switch (request.action()) {
			case RESTORE -> type.setReady(type.getReady() + request.quantity());
			case DISPOSE -> type.setOwned(type.getOwned() - request.quantity());
		}
		EquipmentDamageHandling handling = new EquipmentDamageHandling();
		handling.setEquipmentType(type);
		handling.setQuantity(request.quantity());
		handling.setType(DomainTypes.EquipmentDamageAction.valueOf(request.action().name()));
		handling.setReason(request.reason());
		handling.setOccurredAt(request.occurredAt());
		handling.setRecordedBy(actors.current());
		handling.setIdempotencyKey(key);
		return damageView(damage.save(handling));
	}


	PageResponse<DamageHandlingView> damageHistory(UUID typeId, PageQuery page) {
		types.findById(typeId).orElseThrow(EquipmentTypeNotFoundException::new);
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("occurredAt"), DAMAGE_SORT_FIELDS);
		return PageQueries.toResponse(damage.findByEquipmentTypeId(typeId, pageable), EquipmentTypeService::damageView);
	}


	private static void apply(EquipmentType type, EquipmentTypeInput request) {
		if (request.rate() == null && request.basis() != ApiTypes.EquipmentBasis.MANUAL) {
			throw new EquipmentRateRequiredException();
		}
		type.setName(request.name().strip());
		type.setUnit(request.unit().strip());
		type.setBasis(DomainTypes.EquipmentBasis.valueOf(request.basis().name()));
		type.setRate(request.rate());
		type.setReserve(request.reserveRate());
		type.setMinimum(request.minimumQuantity());
		type.setCompensation(request.compensationUnitPrice());
		type.setActive(request.active());
	}


	private static EquipmentTypeView view(EquipmentType type) {
		return new EquipmentTypeView(type.getId(), type.getName(), type.getUnit(),
				ApiTypes.EquipmentBasis.valueOf(type.getBasis().name()), type.getRate(), type.getReserve(),
				type.getMinimum(), type.getCompensation(), type.isActive());
	}


	private static DamageHandlingView damageView(EquipmentDamageHandling handling) {
		return new DamageHandlingView(handling.getId(), handling.getEquipmentType().getId(),
				ApiTypes.EquipmentDamageAction.valueOf(handling.getType().name()), handling.getQuantity(),
				handling.getReason(), handling.getOccurredAt(), handling.getRecordedBy().getId());
	}
}
