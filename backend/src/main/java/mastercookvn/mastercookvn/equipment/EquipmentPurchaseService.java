package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentPurchaseService {
	private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	private static final LocalDate EARLIEST_DATE = LocalDate.of(1970, 1, 1);

	private static final LocalDate LATEST_DATE = LocalDate.of(2200, 1, 1);

	private static final String PURCHASE_CODE_FORMAT = "NDC-%06d";

	private static final Map<String, String> SORT_FIELDS = Map.of("enteredAt", "enteredAt", "code", "code");

	private final EquipmentPurchaseRepository purchases;

	private final EquipmentPurchaseLineRepository lines;

	private final EquipmentStock stock;

	private final EquipmentActors actors;

	public EquipmentPurchaseService(EquipmentPurchaseRepository purchases, EquipmentPurchaseLineRepository lines,
			EquipmentStock stock, EquipmentActors actors) {
		this.purchases = purchases;
		this.lines = lines;
		this.stock = stock;
		this.actors = actors;
	}


	PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID typeId, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("enteredAt"), SORT_FIELDS);
		Page<EquipmentPurchase> result = purchases.search(startOfDay(from == null ? EARLIEST_DATE : from),
				startOfDay((to == null ? LATEST_DATE : to).plusDays(1)), typeId, pageable);
		Map<UUID, EquipmentPurchaseView> views = views(result.getContent()).stream()
				.collect(Collectors.toMap(EquipmentPurchaseView::id, Function.identity()));
		return PageQueries.toResponse(result, purchase -> views.get(purchase.getId()));
	}


	EquipmentPurchaseView purchase(UUID key, EquipmentPurchaseInput request) {
		actors.lockCapacity();
		Set<UUID> typeIds = new TreeSet<>();
		request.lines().forEach(line -> typeIds.add(line.equipmentTypeId()));
		Map<UUID, EquipmentType> types = stock.lockTypes(typeIds);
		// Type locks make a committed retry visible before its stock effects can
		// repeat.
		Optional<EquipmentPurchase> replay = purchases.findByIdempotencyKey(key);
		if (replay.isPresent()) {
			return views(List.of(replay.get())).getFirst();
		}
		EquipmentPurchase purchase = new EquipmentPurchase();
		purchase.setCode(PURCHASE_CODE_FORMAT.formatted(purchases.nextCodeNumber()));
		purchase.setEnteredAt(request.enteredAt());
		purchase.setSupplierName(request.supplierName());
		purchase.setSupplierPhone(request.supplierPhone());
		purchase.setNotes(request.notes());
		purchase.setEnteredBy(actors.current());
		purchase.setIdempotencyKey(key);
		purchases.save(purchase);
		for (EquipmentPurchaseLineInput input : request.lines()) {
			EquipmentType type = types.get(input.equipmentTypeId());
			EquipmentPurchaseLine line = new EquipmentPurchaseLine();
			line.setReceipt(purchase);
			line.setEquipmentType(type);
			line.setNameSnapshot(type.getName());
			line.setUnitSnapshot(type.getUnit());
			line.setQuantity(input.quantity());
			line.setUnitPrice(input.unitPrice());
			lines.save(line);
			type.setOwned(type.getOwned() + input.quantity());
			type.setReady(type.getReady() + input.quantity());
		}
		return views(List.of(purchase)).getFirst();
	}


	EquipmentPurchaseView purchaseDetail(UUID id) {
		return views(List.of(purchases.findById(id).orElseThrow(EquipmentPurchaseNotFoundException::new))).getFirst();
	}


	private List<EquipmentPurchaseView> views(List<EquipmentPurchase> receipts) {
		Map<UUID, List<EquipmentPurchaseLine>> linesByReceipt = lines
				.findByReceiptIds(receipts.stream().map(EquipmentPurchase::getId).toList()).stream()
				.collect(Collectors.groupingBy(line -> line.getReceipt().getId()));
		return receipts.stream().map(receipt -> {
			List<EquipmentPurchaseLineView> receiptLines = linesByReceipt.getOrDefault(receipt.getId(), List.of())
					.stream()
					.map(line -> new EquipmentPurchaseLineView(line.getEquipmentType().getId(), line.getNameSnapshot(),
							line.getUnitSnapshot(), line.getQuantity(), line.getUnitPrice(),
							line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity()))))
					.toList();
			BigDecimal total = receiptLines.stream().map(EquipmentPurchaseLineView::amount).reduce(BigDecimal.ZERO,
					BigDecimal::add);
			return new EquipmentPurchaseView(receipt.getId(), receipt.getCode(), receipt.getEnteredAt(),
					receipt.getSupplierName(), receipt.getSupplierPhone(), receipt.getNotes(),
					receipt.getEnteredBy().getId(), receiptLines, total);
		}).toList();
	}


	private static OffsetDateTime startOfDay(LocalDate date) {
		return date.atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
	}
}
