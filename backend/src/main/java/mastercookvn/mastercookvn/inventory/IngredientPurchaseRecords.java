package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseLineView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PurchaseFilter;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class IngredientPurchaseRecords {
	private static final Set<String> SORT_FIELDS = Set.of("enteredAt", "code");

	private static final DateTimeFormatter CODE_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

	private final IngredientPurchaseRepository purchases;

	private final IngredientPurchaseLines lines;

	public IngredientPurchaseRecords(IngredientPurchaseRepository purchases, IngredientPurchaseLines lines) {
		this.purchases = purchases;
		this.lines = lines;
	}


	PageResponse<IngredientPurchaseView> search(PurchaseFilter filter, PageQuery page) {
		var pageable = PageQueries.toPageable(page, Sort.Order.desc("enteredAt"), SORT_FIELDS);
		var found = purchases.search(filter.from() == null ? null : BusinessClock.startOf(filter.from()),
				filter.to() == null ? null : BusinessClock.startOf(filter.to().plusDays(1)),
				new IngredientPurchaseRepository.PurchaseMatch(SearchPatterns.contains(filter.q()),
						filter.ingredientId()),
				pageable);
		Map<UUID, List<IngredientPurchaseLine>> grouped = lines
				.byPurchase(found.getContent().stream().map(IngredientPurchase::getId).toList());
		return PageQueries.toResponse(found,
				purchase -> view(purchase, grouped.getOrDefault(purchase.getId(), List.of())));
	}


	IngredientPurchaseView detail(UUID purchaseId) {
		IngredientPurchase purchase = purchases.findById(purchaseId)
				.orElseThrow(IngredientPurchaseNotFoundException::new);
		return view(purchase, lines.forPurchase(purchaseId));
	}


	String nextCode(YearMonth month) {
		String prefix = "PN-" + month.format(CODE_MONTH) + "-";
		List<String> latest = purchases.findCodesStartingWith(prefix + "%", PageRequest.of(0, 1));
		int next = latest.isEmpty() ? 1 : Integer.parseInt(latest.getFirst().substring(prefix.length())) + 1;
		return prefix + String.format("%04d", next);
	}


	static IngredientPurchaseView view(IngredientPurchase purchase, List<IngredientPurchaseLine> lines) {
		List<IngredientPurchaseLineView> views = lines.stream().map(line -> {
			Ingredient ingredient = line.getIngredient();
			BigDecimal amount = InventoryValuation.lineAmount(line.getQuantity(), line.getUnitPrice());
			return new IngredientPurchaseLineView(ingredient.getId(), ingredient.getName(), line.getUnitSnapshot(),
					line.getQuantity(), line.getUnitPrice(), amount,
					line.getUnitPrice().compareTo(ingredient.getCurrentPrice()) != 0);
		}).toList();
		BigDecimal total = views.stream().map(IngredientPurchaseLineView::amount).reduce(BigDecimal.ZERO,
				BigDecimal::add);
		return new IngredientPurchaseView(purchase.getId(), purchase.getCode(), purchase.getEnteredAt(),
				purchase.getSupplierName(), purchase.getSupplierPhone(), purchase.getNotes(),
				purchase.getEnteredBy().getId(),
				purchase.getUpdatedBy() == null ? null : purchase.getUpdatedBy().getId(), purchase.getUpdatedAt(),
				views, total);
	}
}
